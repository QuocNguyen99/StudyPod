package app.studypod.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.SessionState
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.design.PodTheme
import app.studypod.design.toColor
import app.studypod.ui.device.Page
import app.studypod.ui.device.PodKey
import app.studypod.ui.device.PodNavigator
import app.studypod.ui.screens.DeskScreen
import app.studypod.ui.screens.LibraryScreen
import app.studypod.ui.screens.PodScreen
import app.studypod.ui.screens.WorkshopScreen
import kotlinx.coroutines.delay

enum class Screen { Desk, Pod, Library, Workshop }

/** Which screen is open. Lives outside the composition so the Android back key can use it. */
class AppNavigator(private val graph: AppGraph) {
    var screen by mutableStateOf(Screen.Desk)
        private set
    private var cameFrom = Screen.Desk
    val sheets = OpenSheets()
    val pod = PodNavigator(graph) { screen = Screen.Desk }

    init {
        if (graph.session.state.value != SessionState.Idle) openFocus()
    }

    fun startStudy() {
        graph.startStudy()
        openFocus()
    }

    fun openFocus() {
        pod.open(Page.Focus)
        screen = Screen.Pod
    }

    fun openPod() {
        pod.open(if (graph.player.state.value.playing) Page.NowPlaying else Page.Menu)
        screen = Screen.Pod
    }

    fun open(target: Screen) {
        cameFrom = screen
        screen = target
    }

    /** False on the first screen, where a back gesture has nowhere to go. */
    val canGoBack: Boolean get() = screen != Screen.Desk || sheets.any

    /** Returns false on the first screen, where the system should close the app. */
    fun back(): Boolean {
        if (sheets.closeTop()) return true
        when (screen) {
            Screen.Desk -> return false
            Screen.Pod -> pod.press(PodKey.Menu)
            Screen.Library -> screen = cameFrom
            Screen.Workshop -> {
                graph.settings.saveSkin()
                graph.settings.removeUnusedPhotos()
                screen = cameFrom
            }
        }
        return true
    }
}

@Composable
fun App(graph: AppGraph, navigator: AppNavigator, onStatusBar: (lightText: Boolean) -> Unit = {}) {
    val pictures = remember(graph) { PictureLoader(graph.platform.fileSystem, graph.io) }
    val still = remember { graph.platform.reduceMotion() }
    val saveFailed by graph.storage.failed.collectAsState()
    val blocked by graph.blockedNotice.collectAsState()
    LaunchedEffect(blocked) {
        if (blocked == null) return@LaunchedEffect
        if (graph.session.state.value is SessionState.Running) navigator.openFocus()
        // Cleared here and not on the player, so it also goes away when the user leaves the player.
        delay(4_000)
        graph.blockedNotice.value = null
    }
    // The player fills the screen, so the clock and battery signs must stand out against its body.
    val skin by graph.settings.skin.collectAsState()
    val lightText = navigator.screen != Screen.Pod || skin.body.toColor().luminance() < 0.4f
    LaunchedEffect(lightText) { onStatusBar(lightText) }
    PodTheme {
        CompositionLocalProvider(LocalPictures provides pictures, LocalSheets provides navigator.sheets) {
            Box {
                AnimatedContent(
                    navigator.screen,
                    transitionSpec = {
                        when {
                            still -> EnterTransition.None togetherWith ExitTransition.None
                            // The small player on the desk grows until it fills the phone.
                            targetState == Screen.Pod ->
                                (scaleIn(spring(0.82f, 320f), 0.42f) + fadeIn(tween(140))) togetherWith fadeOut(tween(200))
                            initialState == Screen.Pod && targetState == Screen.Desk ->
                                fadeIn(tween(200)) togetherWith (scaleOut(tween(240), 0.42f) + fadeOut(tween(200)))
                            targetState == Screen.Library || targetState == Screen.Workshop ->
                                (slideInVertically(tween(260)) { it / 6 } + fadeIn(tween(200))) togetherWith fadeOut(tween(160))
                            else -> fadeIn(tween(200)) togetherWith (slideOutVertically(tween(220)) { it / 6 } + fadeOut(tween(160)))
                        }
                    },
                ) { screen ->
                    when (screen) {
                        Screen.Desk -> DeskScreen(
                            graph,
                            onStudy = { if (graph.session.state.value is SessionState.Running) navigator.openFocus() else navigator.startStudy() },
                            onListen = navigator::openPod,
                            onLibrary = { navigator.open(Screen.Library) },
                            onWorkshop = { navigator.open(Screen.Workshop) },
                        )
                        Screen.Pod -> PodScreen(
                            graph, navigator.pod,
                            onDesk = { navigator.open(Screen.Desk) },
                            onLibrary = { navigator.open(Screen.Library) },
                            onWorkshop = { navigator.open(Screen.Workshop) },
                        )
                        Screen.Library -> LibraryScreen(graph) { navigator.back() }
                        Screen.Workshop -> WorkshopScreen(graph) { navigator.back() }
                    }
                }
                if (saveFailed) {
                    Text(
                        Strings.SAVE_FAILED, LocalType.current.heading, Desk.ink,
                        Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp)
                            .background(Desk.butter, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp)
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
            }
        }
    }
}

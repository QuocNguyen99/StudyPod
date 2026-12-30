package app.studypod.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.SessionState
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.ui.PodIcon
import app.studypod.ui.Text
import app.studypod.ui.device.BodyKey
import app.studypod.ui.device.Lcd
import app.studypod.ui.device.PodBody
import app.studypod.ui.device.PodControls
import app.studypod.ui.device.PodNavigator

/** The player at full size. During a session only its own keys remain. */
@Composable
fun PodScreen(graph: AppGraph, navigator: PodNavigator, onDesk: () -> Unit, onLibrary: () -> Unit, onWorkshop: () -> Unit) {
    val skin by graph.settings.skin.collectAsState()
    val settings by graph.settings.settings.collectAsState()
    val player by graph.player.state.collectAsState()
    val session by graph.session.state.collectAsState()
    val blocked by graph.blockedNotice.collectAsState()
    val still = remember { graph.platform.reduceMotion() }
    val insets = WindowInsets.safeDrawing.asPaddingValues()
    val feedback = graph.platform.feedback

    val controls = remember(navigator, settings.clickSound, settings.haptics) {
        PodControls(
            onTurn = {
                feedback.tick(settings.clickSound, settings.haptics)
                navigator.turn(it)
            },
            onKey = {
                feedback.press(settings.clickSound, settings.haptics)
                navigator.press(it)
            },
            onHoldCenter = {
                feedback.press(settings.clickSound, settings.haptics)
                navigator.holdCenter()
            },
        )
    }
    val running = session as? SessionState.Running
    val progress = running?.progress
        ?: if (player.durationMs > 0) player.positionMs.toFloat() / player.durationMs else 0f

    Box(Modifier.fillMaxSize()) {
        PodBody(
            skin = skin,
            photoPath = graph.settings::photoPath,
            modifier = Modifier.fillMaxSize(),
            topInset = insets.calculateTopPadding(),
            bottomInset = insets.calculateBottomPadding().coerceAtLeast(16.dp),
            controls = controls,
            tapeProgress = progress,
            playing = player.playing,
            still = still,
            keys = { ink ->
                when {
                    running == null -> {
                        BodyKey(Strings.KEY_STUDY, PodIcon.Timer, ink, onDesk)
                        BodyKey(Strings.KEY_MUSIC, PodIcon.Plus, ink, onLibrary)
                        BodyKey(Strings.KEY_DECORATE, PodIcon.Brush, ink, onWorkshop)
                    }
                    running.stoppingIn != null -> BodyKey(Strings.KEY_CONTINUE, PodIcon.Play, ink, graph.session::cancelStop)
                    else -> BodyKey(Strings.KEY_STOP, PodIcon.Close, ink, graph.session::requestStop)
                }
            },
            lcd = { Lcd(graph, navigator, skin.lcd, it) },
        )
        AnimatedVisibility(
            blocked != null && running != null,
            Modifier.align(Alignment.TopCenter).padding(top = insets.calculateTopPadding() + 4.dp, start = 36.dp, end = 36.dp),
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val minutes = ((running?.remainingMs ?: 0) + 59_999) / 60_000
            Text(
                Strings.blockedApp(blocked.orEmpty(), minutes.toInt()), LocalType.current.heading, Desk.ink,
                Modifier.background(Desk.butter, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Assertive },
                TextAlign.Center,
            )
        }
    }
}

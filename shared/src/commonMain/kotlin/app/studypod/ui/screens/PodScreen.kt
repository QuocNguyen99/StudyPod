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
import app.studypod.core.SessionManager
import app.studypod.core.SessionState
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.ui.PodIcon
import app.studypod.ui.Text
import app.studypod.ui.device.BodyKey
import app.studypod.ui.device.Lcd
import app.studypod.ui.device.Page
import app.studypod.ui.device.PodBody
import app.studypod.ui.device.PodControls
import app.studypod.ui.device.PodKey
import app.studypod.ui.device.PodNavigator
import app.studypod.ui.device.TickPacer
import kotlin.time.TimeSource

/** The player at full size. During a session the keys for music and decorating are gone. */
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
        val pacer = TickPacer()
        val started = TimeSource.Monotonic.markNow()
        // Only what really moved clicks. At the end of a list the wheel goes dead, so the end can be felt.
        fun click(moved: Boolean) {
            if (moved) pacer.strength(started.elapsedNow().inWholeMilliseconds)?.let { feedback.tick(settings.clickSound, settings.haptics, it) }
        }
        PodControls(
            onTouch = { if (settings.haptics) feedback.prepare() },
            onTurn = { click(navigator.turn(it)) },
            onSwipe = { click(navigator.swipe(it)) },
            onCenterDown = { feedback.press(settings.clickSound, settings.haptics, center = true) },
            onKey = {
                // The middle button already clicked on its way down.
                if (it == PodKey.Center) feedback.release(settings.haptics) else feedback.press(settings.clickSound, settings.haptics)
                navigator.press(it)
            },
            onHoldCenter = {
                feedback.press(settings.clickSound, settings.haptics, center = true)
                navigator.holdCenter()
            },
            longList = navigator::hasLongList,
        )
    }
    val running = session as? SessionState.Running
    val progress = running?.progress
        ?: if (player.durationMs > 0) player.positionMs.toFloat() / player.durationMs else 0f
    // The lights around the wheel belong to studying: full of time while winding, then going out one by one.
    val dial = when {
        running != null -> 1f - running.progress
        navigator.entry.page == Page.Timer -> settings.studyMinutes.toFloat() / SessionManager.MAX_MINUTES
        else -> null
    }

    Box(Modifier.fillMaxSize()) {
        PodBody(
            skin = skin,
            photoPath = graph.settings::photoPath,
            modifier = Modifier.fillMaxSize(),
            topInset = insets.calculateTopPadding(),
            bottomInset = insets.calculateBottomPadding().coerceAtLeast(16.dp),
            controls = controls,
            tapeProgress = progress,
            dial = dial,
            playing = player.playing,
            still = still,
            keys = { ink ->
                when {
                    running == null -> {
                        // On a narrow phone, or with large letters, the three share the row instead of pushing the last one out.
                        val share = Modifier.weight(1f, fill = false)
                        BodyKey(Strings.KEY_DESK, PodIcon.Back, ink, onDesk, share)
                        BodyKey(Strings.LIBRARY, PodIcon.Note, ink, onLibrary, share)
                        BodyKey(Strings.KEY_DECORATE, PodIcon.Brush, ink, onWorkshop, share)
                    }
                    running.stoppingIn != null -> BodyKey(Strings.KEY_CONTINUE, PodIcon.Play, ink, graph.session::cancelStop)
                    else -> {
                        // Leaving does not end the session: the desk shows the time left and a way back.
                        BodyKey(Strings.KEY_DESK, PodIcon.Back, ink, onDesk)
                        running.session.otherMusic?.id?.let { id ->
                            BodyKey(Strings.OPEN_MUSIC, PodIcon.Note, ink, { graph.platform.otherMusic.open(id) }, Modifier.weight(1f, fill = false))
                        }
                        BodyKey(Strings.KEY_STOP, PodIcon.Close, ink, graph.session::requestStop)
                    }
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

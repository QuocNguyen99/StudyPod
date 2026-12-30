package app.studypod.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.Ambient
import app.studypod.core.AppGraph
import app.studypod.core.Library
import app.studypod.core.LockStatus
import app.studypod.core.SessionManager
import app.studypod.core.SessionState
import app.studypod.core.StudySource
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.formatTime
import app.studypod.ui.Chip
import app.studypod.ui.IconButton
import app.studypod.ui.KeyButton
import app.studypod.ui.PaperRow
import app.studypod.ui.PaperSheet
import app.studypod.ui.PodIcon
import app.studypod.ui.Text
import app.studypod.ui.TextButton
import app.studypod.ui.cuttingMat
import app.studypod.ui.device.PodBody
import app.studypod.ui.device.PodMiniature
import app.studypod.ui.device.ceilSecond

/** The first screen: choose how long, what to hear and what to lock. Starting opens the player. */
@Composable
fun DeskScreen(graph: AppGraph, onStudy: () -> Unit, onListen: () -> Unit, onLibrary: () -> Unit, onWorkshop: () -> Unit) {
    val skin by graph.settings.skin.collectAsState()
    val settings by graph.settings.settings.collectAsState()
    val library by graph.library.library.collectAsState()
    val session by graph.session.state.collectAsState()
    val lock by graph.platform.blocker.status.collectAsState()
    val locked by graph.platform.blocker.selectedCount.collectAsState()
    var choosingMusic by remember { mutableStateOf(false) }
    var choosingApps by remember { mutableStateOf(false) }
    val running = session as? SessionState.Running
    val type = LocalType.current

    Box(Modifier.fillMaxSize().cuttingMat()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.widthIn(max = 520.dp).fillMaxWidth().height(286.dp)) {
                Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(0.52f).padding(bottom = 14.dp)) {
                    Text(Strings.APP, type.pixelLarge, Desk.butter)
                    Spacer(Modifier.height(10.dp))
                    Text(if (running == null) Strings.DESK_TITLE else Strings.DESK_TITLE_RUNNING, type.title, Desk.onMat, Modifier.semantics { heading() })
                    Spacer(Modifier.height(12.dp))
                    TextButton(Strings.DESK_MUSIC, Desk.onMat, onLibrary, Modifier.offset(x = (-14).dp), PodIcon.Note)
                    TextButton(Strings.DESK_DECORATE, Desk.onMat, onWorkshop, Modifier.offset(x = (-14).dp), PodIcon.Brush)
                }
                PodMiniature(
                    312.dp,
                    Modifier.align(Alignment.TopEnd).offset(x = 2.dp, y = 14.dp).rotate(8f)
                        .clickable(remember { MutableInteractionSource() }, null, role = Role.Button, onClick = if (running == null) onListen else onStudy)
                        .semantics { contentDescription = Strings.JUST_LISTEN },
                ) { shape ->
                    PodBody(skin, graph.settings::photoPath, shape) { SampleLcd(skin.lcd, it) }
                }
            }
            Ticket(if (running == null) 162.dp else 128.dp, Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
                if (running != null) {
                    Text(formatTime(ceilSecond(running.remainingMs)), type.pixelHuge, Desk.ink, Modifier.fillMaxWidth(), TextAlign.Center)
                    Text(Strings.FOCUSING, type.body, Desk.inkSoft, Modifier.fillMaxWidth(), TextAlign.Center)
                    Spacer(Modifier.height(30.dp))
                    KeyButton(Strings.RETURN_TO_SESSION, onStudy, Modifier.fillMaxWidth(), icon = PodIcon.Timer)
                } else {
                    Minutes(settings.studyMinutes) { value -> graph.settings.update { it.copy(studyMinutes = value) } }
                    Spacer(Modifier.height(30.dp))
                    PaperRow(
                        Strings.MUSIC_ROW, sourceName(settings.studySource, library), { choosingMusic = true },
                        icon = PodIcon.Note, trailing = PodIcon.Forward,
                    )
                    PaperRow(
                        Strings.LOCK_ROW, lockSummary(lock, locked), { if (lock != LockStatus.Unsupported) choosingApps = true },
                        icon = PodIcon.Lock, trailing = PodIcon.Forward.takeIf { lock != LockStatus.Unsupported },
                    )
                    Spacer(Modifier.height(10.dp))
                    KeyButton(Strings.START, onStudy, Modifier.fillMaxWidth(), icon = PodIcon.Play)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (running == null) TextButton(Strings.JUST_LISTEN, Desk.onMat, onListen)
            Spacer(Modifier.height(12.dp))
        }
        PaperSheet(choosingMusic, Strings.MUSIC_ROW, { choosingMusic = false }) {
            SourceChoices(settings.studySource, library) { source ->
                graph.settings.update { it.copy(studySource = source) }
                choosingMusic = false
            }
        }
        LockSheet(graph, choosingApps) { choosingApps = false }
    }
}

private fun lockSummary(status: LockStatus, count: Int) = when {
    status == LockStatus.Unsupported -> Strings.LOCK_UNSUPPORTED
    status is LockStatus.NeedsPermission -> Strings.LOCK_NEEDS_PERMISSION
    count == 0 -> Strings.LOCK_NONE
    else -> Strings.lockCount(count)
}

private fun sourceName(source: StudySource, library: Library): String = when (source) {
    is StudySource.Sound -> Strings.ambient(source.ambient)
    StudySource.AllSongs -> if (library.tracks.isEmpty()) Strings.ambient(Ambient.Rain) else Strings.ALL_SONGS
    is StudySource.FromPlaylist -> {
        val list = library.playlists.find { it.id == source.playlistId }
        if (list == null || list.trackIds.isEmpty()) Strings.ambient(Ambient.Rain) else list.name
    }
}

@Composable
private fun SourceChoices(chosen: StudySource, library: Library, onChoose: (StudySource) -> Unit) {
    val type = LocalType.current
    Text(Strings.SOUNDS, type.label, Desk.inkSoft)
    Ambient.entries.forEach {
        val source = StudySource.Sound(it)
        PaperRow(Strings.ambient(it), "", { onChoose(source) }, checked = chosen == source)
    }
    if (library.tracks.isEmpty()) return
    Spacer(Modifier.height(12.dp))
    Text(Strings.SONGS, type.label, Desk.inkSoft)
    PaperRow(Strings.ALL_SONGS, Strings.songCount(library.tracks.size), { onChoose(StudySource.AllSongs) }, checked = chosen == StudySource.AllSongs)
    library.playlists.filter { it.trackIds.isNotEmpty() }.forEach {
        val source = StudySource.FromPlaylist(it.id)
        PaperRow(it.name, Strings.songCount(it.trackIds.size), { onChoose(source) }, checked = chosen == source)
    }
}

@Composable
private fun Minutes(value: Int, onChange: (Int) -> Unit) {
    fun change(by: Int) = onChange((value + by).coerceIn(SessionManager.MIN_MINUTES, SessionManager.MAX_MINUTES))
    val type = LocalType.current
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        IconButton(PodIcon.Minus, Strings.LESS, Desk.ink, { change(-5) }, Modifier.background(Desk.paperEdge, CircleShape))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value.toString(), type.pixelHuge, Desk.ink)
            Spacer(Modifier.width(8.dp))
            Text(Strings.MINUTES, type.heading, Desk.inkSoft, Modifier.padding(bottom = 12.dp))
        }
        IconButton(PodIcon.Plus, Strings.MORE, Desk.ink, { change(5) }, Modifier.background(Desk.paperEdge, CircleShape))
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        listOf(25, 45, 60, 90).forEach { Chip(it.toString(), value == it, { onChange(it) }, Modifier.weight(1f)) }
    }
}

/** A paper slip with two notches and a tear line under the time. */
@Composable
private fun Ticket(tearAt: Dp, modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.drawBehind {
            val corner = 18.dp.toPx()
            val notch = 10.dp.toPx()
            val tear = tearAt.toPx()
            fun outline() = Path().apply {
                moveTo(corner, 0f)
                lineTo(size.width - corner, 0f)
                quadraticTo(size.width, 0f, size.width, corner)
                lineTo(size.width, tear - notch)
                arcTo(Rect(Offset(size.width, tear), notch), 270f, -180f, false)
                lineTo(size.width, size.height - corner)
                quadraticTo(size.width, size.height, size.width - corner, size.height)
                lineTo(corner, size.height)
                quadraticTo(0f, size.height, 0f, size.height - corner)
                lineTo(0f, tear + notch)
                arcTo(Rect(Offset(0f, tear), notch), 90f, -180f, false)
                lineTo(0f, corner)
                quadraticTo(0f, 0f, corner, 0f)
                close()
            }
            translate(0f, 5.dp.toPx()) { drawPath(outline(), Color.Black.copy(alpha = 0.24f)) }
            drawPath(outline(), Desk.paper)
            drawLine(
                Desk.inkSoft.copy(alpha = 0.55f), Offset(notch * 2, tear), Offset(size.width - notch * 2, tear), 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx())),
            )
        }.padding(horizontal = 20.dp, vertical = 16.dp),
    ) { content() }
}

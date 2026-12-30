package app.studypod.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.Library
import app.studypod.core.PickKind
import app.studypod.core.Playlist
import app.studypod.core.Track
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.formatTime
import app.studypod.ui.Artwork
import app.studypod.ui.Chip
import app.studypod.ui.Field
import app.studypod.ui.Icon
import app.studypod.ui.IconButton
import app.studypod.ui.KeyButton
import app.studypod.ui.PaperRow
import app.studypod.ui.PaperSheet
import app.studypod.ui.PodIcon
import app.studypod.ui.ScreenHeader
import app.studypod.ui.Text
import app.studypod.ui.TextButton
import app.studypod.ui.cuttingMat
import kotlinx.coroutines.launch

/** Adding songs, editing their names and covers, and sorting them into playlists. */
@Composable
fun LibraryScreen(graph: AppGraph, onBack: () -> Unit) {
    val library by graph.library.library.collectAsState()
    val progress by graph.importer.progress.collectAsState()
    var showPlaylists by remember { mutableStateOf(false) }
    var trackId by remember { mutableStateOf<String?>(null) }
    var playlistId by remember { mutableStateOf<String?>(null) }
    var naming by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val type = LocalType.current

    fun addMusic() {
        // In the graph's scope, so leaving this screen does not cancel a long import.
        graph.scope.launch {
            val files = graph.platform.filePicker.pick(PickKind.Audio, multiple = true)
            if (files.isEmpty()) return@launch
            val report = graph.importer.import(files)
            message = buildList {
                if (report.added > 0 || report.skipped.isEmpty()) add(Strings.importDone(report.added))
                if (report.skipped.isNotEmpty()) add(Strings.importSkipped(report.skipped))
            }.joinToString("\n")
        }
    }

    Box(Modifier.fillMaxSize().cuttingMat()) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            ScreenHeader(Strings.OPEN_LIBRARY, onBack)
            Row(Modifier.padding(horizontal = 20.dp), Arrangement.spacedBy(8.dp)) {
                Chip(Strings.SONGS, !showPlaylists, { showPlaylists = false }, onPaper = false)
                Chip(Strings.PLAYLISTS, showPlaylists, { showPlaylists = true }, onPaper = false)
            }
            message?.let {
                Text(it, type.small, Desk.butter, Modifier.padding(horizontal = 20.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite })
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    showPlaylists -> PlaylistRows(library) { playlistId = it }
                    library.tracks.isEmpty() -> Empty(Strings.EMPTY_LIBRARY, Strings.EMPTY_LIBRARY_BODY)
                    else -> SongRows(graph, library) { trackId = it }
                }
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                if (showPlaylists) {
                    KeyButton(Strings.NEW_PLAYLIST, { naming = true }, Modifier.fillMaxWidth(), icon = PodIcon.Plus)
                } else {
                    Text(Strings.ADD_MUSIC_HINT, type.small, Desk.onMatSoft, Modifier.padding(bottom = 10.dp))
                    KeyButton(
                        progress?.let { Strings.importing(it.done, it.total) } ?: Strings.ADD_MUSIC, ::addMusic,
                        Modifier.fillMaxWidth(), icon = PodIcon.Plus, enabled = progress == null,
                    )
                }
            }
        }
        // The last item stays in the sheet while it slides away.
        val track = keepLast(library.tracks.find { it.id == trackId })
        PaperSheet(trackId != null && library.tracks.any { it.id == trackId }, Strings.EDIT_SONG, { trackId = null }) {
            if (track != null) SongEditor(graph, track, library) { trackId = null }
        }
        val playlist = keepLast(library.playlists.find { it.id == playlistId })
        PaperSheet(playlistId != null && library.playlists.any { it.id == playlistId }, playlist?.name.orEmpty(), { playlistId = null }) {
            if (playlist != null) PlaylistEditor(graph, playlist, library) { playlistId = null }
        }
        PaperSheet(naming, Strings.NEW_PLAYLIST, { naming = false }) {
            var name by remember { mutableStateOf("") }
            Field(Strings.PLAYLIST_NAME, name, { name = it })
            Spacer(Modifier.height(16.dp))
            KeyButton(
                Strings.SAVE,
                {
                    playlistId = graph.library.createPlaylist(name).id
                    naming = false
                },
                Modifier.fillMaxWidth(), enabled = name.isNotBlank(),
            )
        }
    }
}

@Composable
private fun <T : Any> keepLast(value: T?): T? {
    val holder = remember { arrayOfNulls<Any>(1) }
    if (value != null) holder[0] = value
    @Suppress("UNCHECKED_CAST")
    return holder[0] as T?
}

@Composable
private fun Empty(title: String, body: String) {
    Column(Modifier.fillMaxSize().padding(horizontal = 36.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(title, LocalType.current.title, Desk.onMat, align = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, LocalType.current.body, Desk.onMatSoft, align = TextAlign.Center)
    }
}

@Composable
private fun SongRows(graph: AppGraph, library: Library, onEdit: (String) -> Unit) {
    val type = LocalType.current
    LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
        items(library.tracks, key = { it.id }) { track ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClickLabel = Strings.EDIT_SONG) { onEdit(track.id) }
                    .padding(horizontal = 20.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(graph.library.artPath(track), track.album.ifBlank { track.title }, Modifier.size(50.dp).clip(RoundedCornerShape(6.dp)))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, type.heading, Desk.onMat, maxLines = 1)
                    Text(track.artist.ifBlank { Strings.UNKNOWN_ARTIST }, type.small, Desk.onMatSoft, maxLines = 1)
                }
                Spacer(Modifier.width(10.dp))
                Text(formatTime(track.durationMs), type.pixelSmall, Desk.onMatSoft)
                Spacer(Modifier.width(10.dp))
                Icon(PodIcon.Edit, Desk.onMatSoft, 18.dp)
            }
        }
    }
}

@Composable
private fun PlaylistRows(library: Library, onOpen: (String) -> Unit) {
    if (library.playlists.isEmpty()) {
        Empty(Strings.EMPTY_PLAYLISTS, "")
        return
    }
    val type = LocalType.current
    LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
        items(library.playlists, key = { it.id }) { list ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button) { onOpen(list.id) }.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(list.name, type.heading, Desk.onMat, maxLines = 1)
                    Text(Strings.songCount(list.trackIds.size), type.small, Desk.onMatSoft)
                }
                Icon(PodIcon.Forward, Desk.onMatSoft, 18.dp)
            }
        }
    }
}

@Composable
private fun ColumnScope.SongEditor(graph: AppGraph, track: Track, library: Library, onDone: () -> Unit) {
    var title by remember(track.id) { mutableStateOf(track.title) }
    var artist by remember(track.id) { mutableStateOf(track.artist) }
    var album by remember(track.id) { mutableStateOf(track.album) }
    var confirming by remember(track.id) { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Artwork(graph.library.artPath(track), track.album.ifBlank { track.title }, Modifier.size(104.dp).clip(RoundedCornerShape(8.dp)))
        Column(Modifier.padding(start = 10.dp)) {
            TextButton(
                Strings.CHANGE_COVER, Desk.ink,
                {
                    graph.scope.launch {
                        graph.platform.filePicker.pick(PickKind.Image, multiple = false).firstOrNull()?.let { file ->
                            graph.storage.take(file.path)?.let { graph.library.setArtwork(track.id, it) }
                        }
                    }
                },
                icon = PodIcon.Image,
            )
            if (track.artFile != null) {
                TextButton(Strings.REMOVE_COVER, Desk.inkSoft, { graph.library.setArtwork(track.id, null) }, icon = PodIcon.Close)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    Field(Strings.SONG_TITLE, title, { title = it })
    Spacer(Modifier.height(12.dp))
    Field(Strings.SONG_ARTIST, artist, { artist = it })
    Spacer(Modifier.height(12.dp))
    Field(Strings.SONG_ALBUM, album, { album = it })
    Spacer(Modifier.height(16.dp))
    KeyButton(
        Strings.SAVE,
        {
            graph.library.edit(track.id, title, artist, album)
            onDone()
        },
        Modifier.fillMaxWidth(),
    )
    if (library.playlists.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        Text(Strings.IN_PLAYLISTS, LocalType.current.label, Desk.inkSoft)
        library.playlists.forEach { list ->
            val included = track.id in list.trackIds
            PaperRow(list.name, "", { graph.library.setInPlaylist(list.id, track.id, !included) }, checked = included)
        }
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
        if (confirming) Strings.DELETE_SONG_CONFIRM else Strings.DELETE_SONG, Desk.tomato,
        {
            if (confirming) {
                graph.deleteTrack(track)
                onDone()
            } else {
                confirming = true
            }
        },
        Modifier.align(Alignment.CenterHorizontally), PodIcon.Trash,
    )
}

@Composable
private fun ColumnScope.PlaylistEditor(graph: AppGraph, playlist: Playlist, library: Library, onDone: () -> Unit) {
    var name by remember(playlist.id) { mutableStateOf(playlist.name) }
    Field(
        Strings.PLAYLIST_NAME, name,
        {
            name = it
            graph.library.renamePlaylist(playlist.id, it)
        },
    )
    Spacer(Modifier.height(18.dp))
    Text(Strings.SONGS_IN_PLAYLIST, LocalType.current.label, Desk.inkSoft)
    if (library.tracks.isEmpty()) Text(Strings.EMPTY_LIBRARY, LocalType.current.body, Desk.inkSoft, Modifier.padding(vertical = 12.dp))
    val inside = library.tracksOf(playlist)
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
        itemsIndexed(inside, key = { _, track -> track.id }) { index, track ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                PaperRow(
                    track.title, track.artist, { graph.library.setInPlaylist(playlist.id, track.id, false) },
                    Modifier.weight(1f), checked = true,
                )
                if (index > 0) {
                    IconButton(PodIcon.Up, Strings.MOVE_UP, Desk.inkSoft, { graph.library.moveInPlaylist(playlist.id, index, index - 1) })
                } else {
                    Spacer(Modifier.width(48.dp))
                }
            }
        }
        items(library.tracks - inside.toSet(), key = { it.id }) { track ->
            PaperRow(
                track.title, track.artist, { graph.library.setInPlaylist(playlist.id, track.id, true) },
                Modifier.padding(end = 48.dp), checked = false,
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
        Strings.DELETE_PLAYLIST, Desk.tomato,
        {
            graph.library.deletePlaylist(playlist.id)
            onDone()
        },
        Modifier.align(Alignment.CenterHorizontally), PodIcon.Trash,
    )
}

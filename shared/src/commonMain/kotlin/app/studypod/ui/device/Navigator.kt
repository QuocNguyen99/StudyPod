package app.studypod.ui.device

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.studypod.Strings
import app.studypod.core.Ambient
import app.studypod.core.AppGraph
import app.studypod.core.Library
import app.studypod.core.SessionState
import app.studypod.core.Track

sealed interface Page {
    data object Menu : Page
    data object NowPlaying : Page
    data object Focus : Page
    data object Songs : Page
    data object Playlists : Page
    data class PlaylistSongs(val id: String) : Page
    data object Artists : Page
    data class ArtistSongs(val name: String) : Page
    data object Albums : Page
    data class AlbumSongs(val name: String) : Page
    data object Covers : Page
    data object Sounds : Page
    data object Settings : Page
    data class AddToPlaylist(val trackId: String) : Page
}

class PageRow(
    val label: String,
    val detail: String = "",
    val opens: Boolean = false,
    val track: Track? = null,
    val action: () -> Unit,
)

/** What turning the wheel changes while a song is shown. The middle button switches to the next one. */
enum class PlayingMode { Volume, Scrub, Shuffle, Repeat }

/** An album, or a single song without one, on the cover shelf. */
class Sleeve(val title: String, val artist: String, val tracks: List<Track>)

fun sleeves(library: Library): List<Sleeve> = library.tracks
    .groupBy { it.album.ifBlank { "\u0000${it.id}" } }
    .map { (album, tracks) ->
        val single = album.startsWith("\u0000")
        Sleeve(if (single) tracks.first().title else album, tracks.first().artist, tracks)
    }
    .sortedBy { it.title.lowercase() }

/** The menus inside the player's screen, driven only by the wheel and its keys. */
class PodNavigator(private val graph: AppGraph, private val leave: () -> Unit) {
    class Entry(val page: Page) {
        var selected by mutableIntStateOf(0)
    }

    private val stack = mutableStateListOf(Entry(Page.Menu))
    val entry: Entry get() = stack.last()

    /** Decides which way the pages slide. */
    var goingBack by mutableStateOf(false)
        private set
    var mode by mutableStateOf(PlayingMode.Volume)
        private set

    private val player = graph.player
    private val library get() = graph.library.library.value

    /** Opens the page that fits the moment the player comes up. */
    fun open(page: Page) {
        stack.clear()
        stack.add(Entry(Page.Menu))
        goingBack = false
        if (page != Page.Menu) stack.add(Entry(page))
    }

    fun title(page: Page): String = when (page) {
        Page.Menu -> Strings.APP
        Page.NowPlaying -> Strings.NOW_PLAYING
        Page.Focus -> Strings.STUDY
        Page.Songs -> Strings.SONGS
        Page.Playlists -> Strings.PLAYLISTS
        is Page.PlaylistSongs -> library.playlists.find { it.id == page.id }?.name ?: Strings.PLAYLISTS
        Page.Artists -> Strings.ARTISTS
        is Page.ArtistSongs -> page.name
        Page.Albums -> Strings.ALBUMS
        is Page.AlbumSongs -> page.name
        Page.Covers -> Strings.COVERS
        Page.Sounds -> Strings.SOUNDS
        Page.Settings -> Strings.SETTINGS
        is Page.AddToPlaylist -> Strings.ADD_TO_PLAYLIST
    }

    fun rows(page: Page): List<PageRow> = when (page) {
        Page.Menu -> menu()
        Page.Songs -> songs(library.tracks)
        Page.Playlists -> library.playlists.map {
            PageRow(it.name, it.trackIds.size.toString(), opens = true) { push(Page.PlaylistSongs(it.id)) }
        }
        is Page.PlaylistSongs -> songs(library.playlists.find { it.id == page.id }?.let(library::tracksOf).orEmpty())
        Page.Artists -> library.artists.map { PageRow(it, opens = true) { push(Page.ArtistSongs(it)) } }
        is Page.ArtistSongs -> songs(library.tracks.filter { it.artist == page.name })
        Page.Albums -> library.albums.map { PageRow(it, opens = true) { push(Page.AlbumSongs(it)) } }
        is Page.AlbumSongs -> songs(library.tracks.filter { it.album == page.name })
        Page.Sounds -> Ambient.entries.map {
            PageRow(Strings.ambient(it)) {
                player.playSound(it)
                push(Page.NowPlaying)
            }
        }
        Page.Settings -> settings()
        is Page.AddToPlaylist -> library.playlists.map { list ->
            val included = page.trackId in list.trackIds
            PageRow(list.name, if (included) "✓" else "") {
                graph.library.setInPlaylist(list.id, page.trackId, !included)
            }
        }
        Page.NowPlaying, Page.Focus, Page.Covers -> emptyList()
    }

    private fun menu(): List<PageRow> = buildList {
        if (graph.session.state.value is SessionState.Running) {
            add(PageRow(Strings.STUDY, opens = true) { push(Page.Focus) })
        }
        if (player.state.value.current != null) {
            add(PageRow(Strings.NOW_PLAYING, opens = true) { push(Page.NowPlaying) })
        }
        add(PageRow(Strings.PLAYLISTS, opens = true) { push(Page.Playlists) })
        add(PageRow(Strings.SONGS, opens = true) { push(Page.Songs) })
        add(PageRow(Strings.ARTISTS, opens = true) { push(Page.Artists) })
        add(PageRow(Strings.ALBUMS, opens = true) { push(Page.Albums) })
        add(PageRow(Strings.COVERS, opens = true) { push(Page.Covers) })
        add(PageRow(Strings.SOUNDS, opens = true) { push(Page.Sounds) })
        add(
            PageRow(Strings.SHUFFLE_ALL) {
                val tracks = library.tracks
                if (tracks.isEmpty()) {
                    push(Page.Songs)
                } else {
                    player.setShuffle(true)
                    player.playTracks(tracks, tracks.indices.random())
                    push(Page.NowPlaying)
                }
            },
        )
        add(PageRow(Strings.SETTINGS, opens = true) { push(Page.Settings) })
    }

    private fun settings(): List<PageRow> {
        val settings = graph.settings.settings.value
        val playing = player.state.value
        fun onOff(on: Boolean) = if (on) Strings.ON else Strings.OFF
        return listOf(
            PageRow(Strings.CLICK_SOUND, onOff(settings.clickSound)) {
                graph.settings.update { it.copy(clickSound = !it.clickSound) }
            },
            PageRow(Strings.HAPTICS, onOff(settings.haptics)) {
                graph.settings.update { it.copy(haptics = !it.haptics) }
            },
            PageRow(Strings.SHUFFLE, onOff(playing.shuffle)) { player.setShuffle(!playing.shuffle) },
            PageRow(Strings.REPEAT, Strings.repeat(playing.repeat)) { player.cycleRepeat() },
        )
    }

    private fun songs(tracks: List<Track>): List<PageRow> = tracks.mapIndexed { index, track ->
        PageRow(track.title, track = track) {
            player.playTracks(tracks, index)
            push(Page.NowPlaying)
        }
    }

    /** While a message about the session covers the screen, the lists behind it must not react. */
    private fun noticeOpen(): Boolean {
        val session = graph.session.state.value
        return session is SessionState.Finished || (session as? SessionState.Running)?.stoppingIn != null
    }

    /** The highlighted row. The list may have become shorter since it was chosen. */
    private fun currentRow(page: Page): PageRow? = rows(page).let { it.getOrNull(entry.selected.coerceIn(0, maxOf(0, it.lastIndex))) }

    fun turn(notches: Int) {
        if (noticeOpen()) return
        when (entry.page) {
            Page.NowPlaying -> turnPlaying(notches)
            Page.Focus -> changeVolume(notches)
            Page.Covers -> move(notches, sleeves(library).size)
            else -> move(notches, rows(entry.page).size)
        }
    }

    fun press(key: PodKey) {
        when (val session = graph.session.state.value) {
            is SessionState.Finished -> {
                if (key == PodKey.Center || key == PodKey.Menu) {
                    graph.session.dismissResult()
                    leave()
                }
                return
            }
            is SessionState.Running -> if (session.stoppingIn != null && key == PodKey.Center) {
                graph.session.cancelStop()
                return
            }
            SessionState.Idle -> Unit
        }
        when (key) {
            PodKey.Menu -> back()
            PodKey.Next -> player.next()
            PodKey.Previous -> player.previous()
            PodKey.PlayPause -> graph.togglePlay()
            PodKey.Center -> center()
        }
    }

    /** Holding the middle button on a song offers to put it in a playlist. */
    fun holdCenter() {
        val page = entry.page
        val track = when (page) {
            Page.NowPlaying -> player.track(player.state.value.current)
            is Page.AddToPlaylist -> null
            else -> currentRow(page)?.track
        } ?: return
        push(Page.AddToPlaylist(track.id))
    }

    /** Returns false when already at the first menu. */
    fun back(): Boolean {
        if (stack.size == 1) return false
        goingBack = true
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun select(index: Int) {
        if (noticeOpen()) return
        entry.selected = index
        rows(entry.page).getOrNull(index)?.action?.invoke()
    }

    private fun center() {
        when (entry.page) {
            Page.NowPlaying -> mode = PlayingMode.entries[(mode.ordinal + 1) % PlayingMode.entries.size]
            Page.Focus -> push(Page.NowPlaying)
            Page.Covers -> sleeves(library).let { it.getOrNull(entry.selected.coerceIn(0, maxOf(0, it.lastIndex))) }?.let {
                player.playTracks(it.tracks)
                push(Page.NowPlaying)
            }
            else -> currentRow(entry.page)?.action?.invoke()
        }
    }

    private fun push(page: Page) {
        goingBack = false
        if (page == Page.NowPlaying) mode = PlayingMode.Volume
        stack.add(Entry(page))
    }

    private fun move(notches: Int, count: Int) {
        if (count > 0) entry.selected = (entry.selected.coerceIn(0, count - 1) + notches).coerceIn(0, count - 1)
    }

    private fun turnPlaying(notches: Int) {
        val state = player.state.value
        when (mode) {
            PlayingMode.Volume -> changeVolume(notches)
            PlayingMode.Scrub -> player.seekTo(state.positionMs + notches * maxOf(state.durationMs / 60, 1_000))
            PlayingMode.Shuffle -> player.setShuffle(notches > 0)
            PlayingMode.Repeat -> player.cycleRepeat()
        }
    }

    private fun changeVolume(notches: Int) = player.setVolume(player.state.value.volume + notches * 0.04f)
}

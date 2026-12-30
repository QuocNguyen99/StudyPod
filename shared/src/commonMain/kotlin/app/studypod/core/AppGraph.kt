package app.studypod.core

import app.studypod.Strings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/** The objects that live as long as the process. Create it on the main thread, once. */
class AppGraph(
    val platform: PlatformServices,
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    val io: CoroutineDispatcher = Dispatchers.Default,
) {
    val storage = Storage(platform.fileSystem, platform.dataDir)
    val library = LibraryRepository(storage)
    val settings = SettingsRepository(storage)
    val importer = Importer(storage, library, platform.inspector, platform.now, io)
    val player = PlayerController(
        engine = platform.audio,
        repository = library,
        storage = storage,
        ambientDir = platform.cacheDir / "ambient",
        ambientTitle = Strings::ambient,
        scope = scope,
        io = io,
    )
    val session = SessionManager(storage, player, platform.blocker, scope, platform.now)

    /** Name of the app the user just tried to open while it was blocked. Set by the platform. */
    val blockedNotice = MutableStateFlow<String?>(null)

    init {
        val saved = settings.settings.value
        player.restore(saved.volume, saved.shuffle, saved.repeat)
        player.state
            .map { Triple(it.volume, it.shuffle, it.repeat) }
            .distinctUntilChanged()
            .onEach { (volume, shuffle, repeat) ->
                settings.update { it.copy(volume = volume, shuffle = shuffle, repeat = repeat) }
            }
            .launchIn(scope)
        session.restore()
    }

    fun startStudy() {
        val chosen = settings.settings.value
        session.start(chosen.studyMinutes) { playSource(chosen.studySource) }
    }

    /** The play key. After the phone closed the app during a session, it brings back the music of that session. */
    fun togglePlay() {
        if (session.state.value is SessionState.Running && player.state.value.current == null) {
            playSource(settings.settings.value.studySource)
        } else {
            player.togglePlay()
        }
    }

    fun deleteTrack(track: Track) {
        player.forget(track.id)
        library.deleteTrack(track.id)
    }

    /** Falls back to rain when the chosen songs no longer exist. */
    private fun playSource(source: StudySource) {
        val library = library.library.value
        val songs = when (source) {
            is StudySource.Sound -> return player.playSound(source.ambient)
            is StudySource.AllSongs -> library.tracks
            is StudySource.FromPlaylist ->
                library.playlists.find { it.id == source.playlistId }?.let(library::tracksOf).orEmpty()
        }
        if (songs.isEmpty()) player.playSound(Ambient.Rain) else player.playTracks(songs)
    }
}

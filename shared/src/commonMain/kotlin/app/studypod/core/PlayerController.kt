package app.studypod.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.IOException
import okio.Path
import kotlin.random.Random

/** Something the player can show and play: a song of the library or a built-in sound. */
sealed interface QueueItem {
    data class Song(val trackId: String) : QueueItem
    data class Sound(val ambient: Ambient) : QueueItem
}

data class PlayerState(
    val queue: List<QueueItem> = emptyList(),
    val index: Int = -1,
    val playing: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val volume: Float = 0.8f,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.All,
    val error: String? = null,
) {
    val current: QueueItem? get() = queue.getOrNull(index)
}

class PlayerController(
    private val engine: AudioEngine,
    private val repository: LibraryRepository,
    private val storage: Storage,
    private val ambientDir: Path,
    private val ambientTitle: (Ambient) -> String,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher,
    private val random: Random = Random.Default,
) : AudioEngine.Listener {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** The queue before shuffling, to restore the order when shuffle is turned off. */
    private var ordered: List<QueueItem> = emptyList()
    private var ticker: Job? = null
    private var loading: Job? = null
    private var failures = 0

    /** Whether the item being loaded starts by itself. The keys may change this while it loads. */
    private var playWhenLoaded = false

    /** Two loads at once would write the same generated file. */
    private val ambientLock = Mutex()

    /** 1 normally. A session lowers it to fade out without touching the user's volume. */
    private var fade = 1f

    /** While true the queue starts again at its end, so a session is never silent halfway. */
    var endless: Boolean = false

    init {
        engine.listener = this
    }

    fun track(item: QueueItem?): Track? =
        (item as? QueueItem.Song)?.let { song -> repository.library.value.tracks.find { it.id == song.trackId } }

    fun restore(volume: Float, shuffle: Boolean, repeat: RepeatMode) {
        _state.update { it.copy(volume = volume, shuffle = shuffle, repeat = repeat) }
        applyVolume()
    }

    fun playTracks(tracks: List<Track>, startAt: Int = 0) =
        playQueue(tracks.map { QueueItem.Song(it.id) }, startAt)

    fun playSound(ambient: Ambient) = playQueue(listOf(QueueItem.Sound(ambient)), 0)

    private fun playQueue(items: List<QueueItem>, startAt: Int) {
        if (items.isEmpty()) return
        ordered = items
        failures = 0
        val first = items[startAt.coerceIn(items.indices)]
        val queue = if (_state.value.shuffle) listOf(first) + (items - first).shuffled(random) else items
        _state.update { it.copy(queue = queue, index = queue.indexOf(first), error = null) }
        loadCurrent(autoPlay = true)
    }

    fun togglePlay() {
        val state = _state.value
        when {
            state.current == null -> playTracks(repository.library.value.tracks)
            loading?.isActive == true -> playWhenLoaded = !playWhenLoaded
            state.playing -> engine.pause()
            else -> engine.play()
        }
    }

    fun pause() {
        playWhenLoaded = false
        engine.pause()
    }

    fun next() = step(1, wrap = true)

    /** Like every player: the first press goes to the start of the song, the next one to the song before. */
    fun previous() {
        if (engine.positionMs > 3_000) seekTo(0) else step(-1, wrap = true)
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        engine.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun setVolume(volume: Float) {
        _state.update { it.copy(volume = volume.coerceIn(0f, 1f)) }
        applyVolume()
    }

    fun setFade(value: Float) {
        fade = value.coerceIn(0f, 1f)
        applyVolume()
    }

    fun setShuffle(on: Boolean) {
        val current = _state.value.current
        val queue = when {
            current == null -> ordered
            on -> listOf(current) + (ordered - current).shuffled(random)
            else -> ordered
        }
        _state.update { it.copy(shuffle = on, queue = queue, index = queue.indexOf(current)) }
    }

    fun cycleRepeat() = _state.update {
        it.copy(repeat = RepeatMode.entries[(it.repeat.ordinal + 1) % RepeatMode.entries.size])
    }

    /** Takes a deleted song out of the queue. */
    fun forget(trackId: String) {
        val gone = QueueItem.Song(trackId)
        val state = _state.value
        if (gone !in state.queue) return
        val wasCurrent = state.current == gone
        val position = state.index
        ordered = ordered - gone
        val queue = state.queue - gone
        if (queue.isEmpty()) return clear()
        val index = if (wasCurrent) position % queue.size else queue.indexOf(state.current)
        _state.update { it.copy(queue = queue, index = index) }
        if (wasCurrent) loadCurrent(autoPlay = state.playing)
    }

    /** Stops and forgets the queue, so that the phone no longer counts StudyPod among the music apps in use. */
    fun clear() {
        loading?.cancel()
        ordered = emptyList()
        engine.stop()
        stopTicker()
        _state.update { it.copy(queue = emptyList(), index = -1, playing = false, positionMs = 0, durationMs = 0) }
    }

    private fun step(by: Int, wrap: Boolean) {
        val state = _state.value
        if (state.queue.isEmpty()) return
        val target = state.index + by
        if (target !in state.queue.indices && !wrap) {
            seekTo(0)
            engine.pause()
            return
        }
        _state.update { it.copy(index = target.mod(state.queue.size), error = null) }
        loadCurrent(autoPlay = true)
    }

    private fun loadCurrent(autoPlay: Boolean) {
        val item = _state.value.current ?: return
        loading?.cancel()
        playWhenLoaded = autoPlay
        loading = scope.launch {
            val playable = when (item) {
                is QueueItem.Song -> track(item)?.let {
                    PlayableItem(repository.mediaPath(it), it.title, it.artist, it.album, repository.artPath(it), loop = false)
                }
                is QueueItem.Sound -> PlayableItem(
                    path = ambientFile(item.ambient) ?: return@launch,
                    title = ambientTitle(item.ambient),
                    artist = "StudyPod",
                    album = "",
                    artPath = null,
                    loop = true,
                )
            } ?: return@launch
            _state.update { it.copy(positionMs = 0, durationMs = track(item)?.durationMs ?: 0) }
            engine.load(playable, playWhenLoaded)
            applyVolume()
        }
    }

    private suspend fun ambientFile(ambient: Ambient): Path? = try {
        ambientLock.withLock { withContext(io) { AmbientSynth.ensure(storage.fs, ambientDir, ambient) } }
    } catch (e: IOException) {
        _state.update { it.copy(error = e.message ?: "IO") }
        null
    }

    private fun applyVolume() {
        // Squared, because loudness follows a curve and a linear wheel feels jumpy at the quiet end.
        val volume = _state.value.volume
        engine.setVolume(volume * volume * fade)
    }

    override fun onPlayingChanged(playing: Boolean) {
        _state.update { it.copy(playing = playing) }
        if (playing) {
            failures = 0
            startTicker()
        } else {
            stopTicker()
        }
    }

    override fun onEnded() {
        when {
            _state.value.repeat == RepeatMode.One -> {
                seekTo(0)
                engine.play()
            }
            else -> step(1, wrap = endless || _state.value.repeat == RepeatMode.All)
        }
    }

    override fun onError(message: String) {
        failures++
        val queueSize = _state.value.queue.size
        _state.update { it.copy(error = message, playing = false) }
        // Skip a damaged file, but stop once every song of the queue has failed.
        if (failures < queueSize) step(1, wrap = true)
    }

    override fun onRemoteNext() = next()
    override fun onRemotePrevious() = previous()

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (true) {
                _state.update {
                    it.copy(
                        positionMs = engine.positionMs,
                        durationMs = engine.durationMs.takeIf { d -> d > 0 } ?: it.durationMs,
                    )
                }
                delay(250)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }
}

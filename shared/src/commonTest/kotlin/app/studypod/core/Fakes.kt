package app.studypod.core

import kotlinx.coroutines.flow.MutableStateFlow
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

val ROOT = "/data".toPath()

class FakeEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null
    override var positionMs = 0L
    override var durationMs = 200_000L
    val loaded = mutableListOf<PlayableItem>()
    var loudness = 1f
    var playing = false
    var broken = false

    override fun load(item: PlayableItem, autoPlay: Boolean) {
        loaded += item
        positionMs = 0
        if (broken) listener?.onError("broken") else if (autoPlay) play()
    }

    override fun play() {
        playing = true
        listener?.onPlayingChanged(true)
    }

    override fun pause() {
        playing = false
        listener?.onPlayingChanged(false)
    }

    override fun seekTo(positionMs: Long) {
        this.positionMs = positionMs
    }

    override fun setVolume(volume: Float) {
        loudness = volume
    }

    override fun stop() = pause()
}

class FakeBlocker(ready: Boolean = true) : AppBlocker {
    override val status = MutableStateFlow(if (ready) LockStatus.Ready else LockStatus.NeedsPermission(listOf(LockPermission.ScreenTime)))
    override val selectedCount = MutableStateFlow(2)
    override val usesSystemPicker = false
    var blockedUntil: Long? = null
    var refuses = false

    override fun refresh() = Unit
    override fun request(permission: LockPermission) = Unit
    override fun openSystemPicker() = Unit
    override suspend fun installedApps() = emptyList<BlockableApp>()
    var ids = setOf("a", "b")
    override fun selectedIds() = ids
    override fun select(ids: Set<String>) = Unit
    override fun block(endsAt: Long): Boolean {
        if (refuses) return false
        blockedUntil = endsAt
        return true
    }

    override fun unblock() {
        blockedUntil = null
    }
}

class FakeOtherMusic : OtherMusic {
    val keys = mutableListOf<String>()
    override suspend fun apps() = listOf(BlockableApp("b", "B Music"))
    override fun open(id: String) { keys += "open $id" }
    override fun playPause(id: String?) { keys += "playPause $id" }
    override fun pause() { keys += "pause" }
    override fun next() { keys += "next" }
    override fun previous() { keys += "previous" }
    override fun changeVolume(steps: Int): Boolean { keys += "volume $steps"; return true }
}

/** Accepts every file except those whose content says it is broken. */
class FakeInspector(private val fs: FakeFileSystem, private val info: MediaInfo = MediaInfo(null, null, null, 1_000, null)) : MediaInspector {
    override suspend fun inspect(path: Path) = info.takeIf { fs.read(path) { readUtf8() } != "broken" }
}

fun track(id: String, title: String = id) = Track(id = id, title = title, fileName = "$id.mp3")

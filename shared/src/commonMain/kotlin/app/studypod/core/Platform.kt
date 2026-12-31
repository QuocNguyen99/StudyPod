package app.studypod.core

import kotlinx.coroutines.flow.StateFlow
import okio.FileSystem
import okio.Path

/** Everything the shared code needs from the phone. Built once per process by each platform. */
class PlatformServices(
    val fileSystem: FileSystem,
    val dataDir: Path,
    val cacheDir: Path,
    val audio: AudioEngine,
    val inspector: MediaInspector,
    val blocker: AppBlocker,
    val feedback: Feedback,
    val filePicker: FilePicker,
    val now: () -> Long,
    /** Milliseconds the user's clock is ahead of UTC at a given time. */
    val utcOffset: (Long) -> Long,
    val reduceMotion: () -> Boolean,
    val otherMusic: OtherMusic = NoOtherMusic,
)

data class PlayableItem(
    val path: Path,
    val title: String,
    val artist: String,
    val album: String,
    val artPath: Path?,
    val loop: Boolean,
)

/** Plays one file at a time. The queue lives in [PlayerController]. Called on the main thread only. */
interface AudioEngine {
    var listener: Listener?
    val positionMs: Long
    val durationMs: Long

    fun load(item: PlayableItem, autoPlay: Boolean)
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun setVolume(volume: Float)
    fun stop()

    interface Listener {
        fun onPlayingChanged(playing: Boolean)
        fun onEnded()
        fun onError(message: String)
        fun onRemoteNext()
        fun onRemotePrevious()
    }
}

class MediaInfo(
    val title: String?,
    val artist: String?,
    val album: String?,
    val durationMs: Long,
    val artwork: ByteArray?,
)

interface MediaInspector {
    /** Returns null when the phone cannot read the file as audio. */
    suspend fun inspect(path: Path): MediaInfo?
}

enum class PickKind { Audio, Image }

/** A file the user chose, already copied to a place the app may read. */
class PickedFile(val path: Path, val name: String)

interface FilePicker {
    /** Returns an empty list when the user cancels. */
    suspend fun pick(kind: PickKind, multiple: Boolean): List<PickedFile>
}

interface Feedback {
    /** A finger touched the wheel. Wakes the motor, so that the first notch is felt without delay. */
    fun prepare()

    /** One notch of the wheel. [strength] is up to 1, and lower when the wheel turns fast. */
    fun tick(sound: Boolean, haptic: Boolean, strength: Float)

    /** A button goes down. The middle one, [center], answers shorter and drier, and [release] follows. */
    fun press(sound: Boolean, haptic: Boolean, center: Boolean = false)

    /** The middle button comes back up. Much weaker than [press], and silent. */
    fun release(haptic: Boolean)
}

enum class LockPermission { ScreenTime, UsageAccess, DrawOverApps, Notifications }

sealed interface LockStatus {
    data object Unsupported : LockStatus
    data class NeedsPermission(val missing: List<LockPermission>) : LockStatus
    data object Ready : LockStatus
}

class BlockableApp(val id: String, val name: String)

/** Reaches the music app of the user, for sessions in which StudyPod itself stays silent. */
interface OtherMusic {
    /** Installed apps that play music. Empty where the phone does not tell. */
    suspend fun apps(): List<BlockableApp>
    fun open(id: String)

    /** Opens the app [id] instead when it has not played yet: the phone would wake the app that played last, which may be another one. */
    fun playPause(id: String?)
    fun pause()
    fun next()
    fun previous()

    /** Changes the volume of the phone by [steps]. Returns false when it stayed the same. */
    fun changeVolume(steps: Int): Boolean
}

/** iOS lets no app control the music of another one. */
object NoOtherMusic : OtherMusic {
    override suspend fun apps() = emptyList<BlockableApp>()
    override fun open(id: String) = Unit
    override fun playPause(id: String?) = Unit
    override fun pause() = Unit
    override fun next() = Unit
    override fun previous() = Unit
    override fun changeVolume(steps: Int) = false
}

/** Blocks other apps while a session runs. */
interface AppBlocker {
    val status: StateFlow<LockStatus>
    val selectedCount: StateFlow<Int>

    /** True on iOS, where only the system may show the list of installed apps. */
    val usesSystemPicker: Boolean

    /** Reads permissions again, for example after the user returns from system settings. */
    fun refresh()
    fun request(permission: LockPermission)
    fun openSystemPicker()

    suspend fun installedApps(): List<BlockableApp>
    fun selectedIds(): Set<String>
    fun select(ids: Set<String>)

    /** Returns false when the phone refused to block. */
    fun block(endsAt: Long): Boolean
    fun unblock()
}

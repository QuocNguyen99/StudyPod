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
    val reduceMotion: () -> Boolean,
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
    /** One notch of the wheel. */
    fun tick(sound: Boolean, haptic: Boolean)

    /** A button press. */
    fun press(sound: Boolean, haptic: Boolean)
}

enum class LockPermission { ScreenTime, UsageAccess, DrawOverApps, Notifications }

sealed interface LockStatus {
    data object Unsupported : LockStatus
    data class NeedsPermission(val missing: List<LockPermission>) : LockStatus
    data object Ready : LockStatus
}

class BlockableApp(val id: String, val name: String)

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

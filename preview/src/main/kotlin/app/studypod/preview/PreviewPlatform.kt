package app.studypod.preview

import app.studypod.core.AppBlocker
import app.studypod.core.AudioEngine
import app.studypod.core.BlockableApp
import app.studypod.core.Feedback
import app.studypod.core.FilePicker
import app.studypod.core.LockPermission
import app.studypod.core.LockStatus
import app.studypod.core.MediaInfo
import app.studypod.core.MediaInspector
import app.studypod.core.PickKind
import app.studypod.core.PickedFile
import app.studypod.core.PlatformServices
import app.studypod.core.PlayableItem
import kotlinx.coroutines.flow.MutableStateFlow
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import java.awt.FileDialog
import java.awt.Frame
import java.nio.file.Files
import java.util.TimeZone

/**
 * Stand-ins that let the interface run in a desktop window. Nothing here ships in the phone apps:
 * the engine keeps time but makes no sound, and no app is ever blocked.
 */
fun previewServices(dir: Path): PlatformServices = PlatformServices(
    fileSystem = FileSystem.SYSTEM,
    dataDir = dir / "data",
    cacheDir = dir / "cache",
    audio = SilentEngine(),
    inspector = NameOnlyInspector,
    blocker = PreviewBlocker(),
    feedback = NoFeedback,
    filePicker = DialogPicker,
    now = System::currentTimeMillis,
    utcOffset = { TimeZone.getDefault().getOffset(it).toLong() },
    reduceMotion = { false },
)

class SilentEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null
    override val durationMs: Long = 0
    override val positionMs: Long
        get() = base + if (startedAt == 0L) 0 else System.currentTimeMillis() - startedAt
    private var base = 0L
    private var startedAt = 0L

    override fun load(item: PlayableItem, autoPlay: Boolean) {
        base = 0
        startedAt = 0
        if (autoPlay) play()
    }

    override fun play() {
        startedAt = System.currentTimeMillis()
        listener?.onPlayingChanged(true)
    }

    override fun pause() {
        base = positionMs
        startedAt = 0
        listener?.onPlayingChanged(false)
    }

    override fun seekTo(positionMs: Long) {
        base = positionMs
        if (startedAt != 0L) startedAt = System.currentTimeMillis()
    }

    override fun setVolume(volume: Float) = Unit
    override fun stop() = pause()
}

private object NameOnlyInspector : MediaInspector {
    override suspend fun inspect(path: Path) = MediaInfo(null, null, null, 180_000, null)
}

private object NoFeedback : Feedback {
    override fun prepare() = Unit
    override fun tick(sound: Boolean, haptic: Boolean, strength: Float) = Unit
    override fun press(sound: Boolean, haptic: Boolean, center: Boolean) = Unit
    override fun release(haptic: Boolean) = Unit
}

private object DialogPicker : FilePicker {
    override suspend fun pick(kind: PickKind, multiple: Boolean): List<PickedFile> {
        val dialog = FileDialog(null as Frame?, "StudyPod", FileDialog.LOAD).apply { isMultipleMode = multiple; isVisible = true }
        return dialog.files.map { file ->
            // The importer deletes what it is given, so it must get a copy.
            val copy = Files.createTempFile("studypod", file.name)
            file.copyTo(copy.toFile(), overwrite = true)
            PickedFile(copy.toOkioPath(), file.name)
        }
    }
}

private class PreviewBlocker : AppBlocker {
    override val status = MutableStateFlow<LockStatus>(LockStatus.Ready)
    override val selectedCount = MutableStateFlow(0)
    override val usesSystemPicker = false
    private var selected = emptySet<String>()

    override fun refresh() = Unit
    override fun request(permission: LockPermission) = Unit
    override fun openSystemPicker() = Unit
    override suspend fun installedApps() = listOf("TikTok", "Facebook", "Instagram", "YouTube").map { BlockableApp(it, it) }
    override fun selectedIds() = selected
    override fun select(ids: Set<String>) {
        selected = ids
        selectedCount.value = ids.size
    }

    override fun block(endsAt: Long) = true
    override fun unblock() = Unit
}

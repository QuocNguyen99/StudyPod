package app.studypod.android

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.studypod.core.AppGraph
import app.studypod.core.PickKind
import app.studypod.core.PlatformServices
import app.studypod.ui.AppNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.util.TimeZone

/** The objects shared by the activity and the two services. One per process, made on the main thread. */
class StudyPodRuntime private constructor(context: Context) {
    val audio = AndroidAudioEngine(context)
    val picker = AndroidFilePicker(context)
    val blocker = AndroidAppBlocker(context)
    val graph = AppGraph(
        PlatformServices(
            fileSystem = FileSystem.SYSTEM,
            dataDir = context.filesDir.toOkioPath() / "studypod",
            cacheDir = context.cacheDir.toOkioPath(),
            audio = audio,
            inspector = AndroidMediaInspector(),
            blocker = blocker,
            feedback = AndroidFeedback(context, FileSystem.SYSTEM, context.cacheDir.toOkioPath() / "clicks"),
            filePicker = picker,
            now = System::currentTimeMillis,
            utcOffset = { TimeZone.getDefault().getOffset(it).toLong() },
            reduceMotion = { !ValueAnimator.areAnimatorsEnabled() },
            otherMusic = AndroidOtherMusic(context),
        ),
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
        Dispatchers.IO,
    )
    val navigator = AppNavigator(graph)

    /** For songs whose request was lost because Android closed the app behind the file picker. */
    fun importSongs(uris: List<Uri>) {
        graph.scope.launch { graph.importer.import(picker.copy(uris, PickKind.Audio)) }
    }

    companion object {
        private var instance: StudyPodRuntime? = null

        fun get(context: Context): StudyPodRuntime =
            instance ?: StudyPodRuntime(context.applicationContext).also { instance = it }
    }
}

/** Opens the app's only activity, or brings it back to the front. */
internal fun Context.appIntent(): Intent =
    checkNotNull(packageManager.getLaunchIntentForPackage(packageName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP)

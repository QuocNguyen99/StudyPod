package app.studypod.ios

import androidx.compose.ui.window.ComposeUIViewController
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.studypod.core.AppGraph
import app.studypod.core.PlatformServices
import app.studypod.ui.App
import app.studypod.ui.AppNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath
import okio.SYSTEM
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDate
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTimeZone
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIViewController

/** The whole app. Swift creates one and keeps it for the life of the process. */
class StudyPodApp(bridge: ScreenTimeBridge, private val onStatusBar: (lightText: Boolean) -> Unit) {
    private val blocker = IosAppBlocker(bridge)
    private val graph: AppGraph
    private val navigator: AppNavigator

    init {
        val cache = folder(NSCachesDirectory)
        graph = AppGraph(
            PlatformServices(
                fileSystem = FileSystem.SYSTEM,
                dataDir = folder(NSApplicationSupportDirectory) / "studypod",
                cacheDir = cache,
                audio = IosAudioEngine(),
                inspector = IosMediaInspector(),
                blocker = blocker,
                feedback = IosFeedback(FileSystem.SYSTEM, cache / "clicks"),
                filePicker = IosFilePicker(cache / "inbox"),
                now = { (NSDate().timeIntervalSince1970 * 1000).toLong() },
                utcOffset = { NSTimeZone.localTimeZone.secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(it / 1000.0)) * 1000 },
                reduceMotion = { UIAccessibilityIsReduceMotionEnabled() },
            ),
            CoroutineScope(SupervisorJob() + Dispatchers.Main),
            Dispatchers.IO,
        )
        navigator = AppNavigator(graph)
    }

    fun viewController(): UIViewController = ComposeUIViewController {
        App(graph, navigator, onStatusBar)
        // The swipe from the left edge. iOS recognises it, so it wins over whatever lies below the finger.
        NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None), isBackEnabled = navigator.canGoBack) { navigator.back() }
    }

    /** Call when the permission or the chosen apps may have changed. */
    fun refreshLock() = blocker.refresh()

    private fun folder(directory: NSSearchPathDirectory): Path =
        (NSSearchPathForDirectoriesInDomains(directory, NSUserDomainMask, true).first() as String).toPath()
}

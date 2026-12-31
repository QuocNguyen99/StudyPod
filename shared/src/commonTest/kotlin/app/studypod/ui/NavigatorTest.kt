package app.studypod.ui

import app.studypod.core.StudySource
import app.studypod.core.FakeOtherMusic
import app.studypod.Strings
import app.studypod.core.AppGraph
import app.studypod.core.FakeBlocker
import app.studypod.core.FakeEngine
import app.studypod.core.FakeInspector
import app.studypod.core.Feedback
import app.studypod.core.FilePicker
import app.studypod.core.PickKind
import app.studypod.core.PickedFile
import app.studypod.core.PlatformServices
import app.studypod.core.ROOT
import app.studypod.core.SessionState
import app.studypod.core.track
import app.studypod.ui.device.Page
import app.studypod.ui.device.PodKey
import app.studypod.ui.device.PodNavigator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class NavigatorTest {
    private val other = FakeOtherMusic()

    private fun TestScope.graph(songs: Int): AppGraph {
        val fs = FakeFileSystem()
        val services = PlatformServices(
            fileSystem = fs, dataDir = ROOT, cacheDir = ROOT / "cache", audio = FakeEngine(), inspector = FakeInspector(fs),
            blocker = FakeBlocker(), feedback = Silent, filePicker = NoFiles, now = { 0L }, utcOffset = { 0L }, reduceMotion = { false }, otherMusic = other,
        )
        return AppGraph(services, backgroundScope, StandardTestDispatcher(testScheduler)).apply {
            library.addTracks((1..songs).map { track("t$it") })
        }
    }

    @Test
    fun theKeysReachTheOtherMusicAppUntilTheUserPlaysASong() = runTest {
        val graph = graph(3)
        graph.player.playTracks(graph.library.library.value.tracks)
        runCurrent()
        graph.settings.update { it.copy(studySource = StudySource.OtherApp("b", "B")) }
        graph.startStudy()
        assertEquals(null, graph.player.state.value.current)
        val pod = PodNavigator(graph) {}.apply { open(Page.Focus) }
        listOf(PodKey.PlayPause, PodKey.Next, PodKey.Previous, PodKey.Center).forEach(pod::press)
        pod.turn(1)
        assertEquals(listOf("playPause b", "next", "previous", "open b", "volume 1"), other.keys)

        graph.player.playTracks(graph.library.library.value.tracks)
        runCurrent()
        pod.press(PodKey.Next)
        assertEquals(5, other.keys.size)
        assertEquals(1, graph.player.state.value.index)
    }

    @Test
    fun aSwipeMovesTheSelectionWithTheFingerAndRaisesVolumeAndTime() = runTest {
        val graph = graph(3)
        val pod = PodNavigator(graph) {}.apply { open(Page.Songs) }
        assertTrue(pod.swipe(1))
        assertEquals(1, pod.entry.selected)
        assertTrue(pod.swipe(-1))
        assertFalse(pod.swipe(-1))
        pod.open(Page.Timer)
        val before = graph.settings.settings.value.studyMinutes
        assertTrue(pod.swipe(-2))
        assertEquals(before + 10, graph.settings.settings.value.studyMinutes)
    }

    @Test
    fun theWheelGoesDeadAtBothEndsOfAList() = runTest {
        val pod = PodNavigator(graph(3)) {}.apply { open(Page.Songs) }
        assertFalse(pod.turn(-1))
        assertTrue(pod.turn(1))
        assertTrue(pod.turn(5))
        assertEquals(2, pod.entry.selected)
        assertFalse(pod.turn(1))
        assertTrue(pod.turn(-1))
    }

    @Test
    fun anEmptyListNeverClicks() = runTest {
        assertFalse(PodNavigator(graph(0)) {}.apply { open(Page.Songs) }.turn(1))
    }

    @Test
    fun onlyLongListsSpeedUp() = runTest {
        val short = PodNavigator(graph(20)) {}
        short.open(Page.Songs)
        assertFalse(short.hasLongList())
        val long = PodNavigator(graph(21)) {}
        long.open(Page.Songs)
        assertTrue(long.hasLongList())
        long.open(Page.NowPlaying)
        assertFalse(long.hasLongList())
    }

    @Test
    fun theVolumeGoesDeadAtItsLimits() = runTest {
        val graph = graph(1)
        val pod = PodNavigator(graph) {}.apply { open(Page.NowPlaying) }
        graph.player.setVolume(0.98f)
        assertTrue(pod.turn(1))
        assertFalse(pod.turn(1))
        graph.player.setVolume(0f)
        assertFalse(pod.turn(-1))
    }

    @Test
    fun shuffleClicksOnlyWhenItSwitches() = runTest {
        val graph = graph(1)
        val pod = PodNavigator(graph) {}.apply { open(Page.NowPlaying) }
        graph.player.setShuffle(false)
        while (pod.mode.name != "Shuffle") pod.press(PodKey.Center)
        assertTrue(pod.turn(1))
        assertFalse(pod.turn(1))
        assertTrue(pod.turn(-1))
    }

    @Test
    fun menuGoesUpStepByStepAndThenToTheDesk() = runTest {
        var left = 0
        val pod = PodNavigator(graph(1)) { left++ }.apply { open(Page.Songs) }
        pod.press(PodKey.Menu)
        assertEquals(Page.Menu, pod.entry.page)
        assertEquals(0, left)
        pod.press(PodKey.Menu)
        assertEquals(1, left)
    }

    @Test
    fun aSessionKeepsRunningWhenTheUserGoesToTheDesk() = runTest {
        var left = 0
        val graph = graph(1)
        val pod = PodNavigator(graph) { left++ }
        graph.startStudy()
        pod.open(Page.Focus)
        repeat(2) { pod.press(PodKey.Menu) }
        assertEquals(1, left)
        assertTrue(graph.session.state.value is SessionState.Running)
    }

    @Test
    fun backGoesFromEveryScreenToTheDeskAndStopsThere() = runTest {
        val nav = AppNavigator(graph(1))
        assertFalse(nav.canGoBack)
        nav.openPod()
        nav.open(Screen.Library)
        for (expected in listOf(Screen.Pod, Screen.Desk)) {
            assertTrue(nav.canGoBack)
            assertTrue(nav.back())
            assertEquals(expected, nav.screen)
        }
        assertFalse(nav.canGoBack)
        assertFalse(nav.back())
    }

    @Test
    fun backClosesAnOpenSheetFirst() = runTest {
        val nav = AppNavigator(graph(1))
        lateinit var close: () -> Unit
        close = { nav.sheets.remove(close) }
        nav.sheets.add(close)
        assertTrue(nav.canGoBack)
        assertTrue(nav.back())
        assertFalse(nav.canGoBack)
    }

    @Test
    fun menuDoesNothingWhileTheStopMessageIsShown() = runTest {
        var left = 0
        val graph = graph(1)
        val pod = PodNavigator(graph) { left++ }
        graph.startStudy()
        pod.open(Page.Focus)
        graph.session.requestStop()
        runCurrent()
        repeat(3) { pod.press(PodKey.Menu) }
        assertEquals(Page.Focus, pod.entry.page)
        assertEquals(0, left)
    }

    @Test
    fun theWheelWindsTheTimerAndTheMiddleButtonStartsIt() = runTest {
        val graph = graph(1)
        val pod = PodNavigator(graph) {}
        assertEquals(Page.Timer, pod.run { select(0); entry.page })
        assertTrue(pod.turn(2))
        assertEquals(35, graph.settings.settings.value.studyMinutes)
        assertTrue(pod.turn(-99))
        assertFalse(pod.turn(-1), "the shortest session is the end of the scale")
        assertTrue(pod.turn(99))
        assertFalse(pod.turn(1), "so is the longest")
        pod.press(PodKey.Center)
        assertEquals(Page.Focus, pod.entry.page)
        assertEquals(180, (graph.session.state.value as SessionState.Running).session.minutes)
        pod.press(PodKey.Menu)
        assertTrue(pod.rows(Page.Menu).none { it.label == Strings.TIMER }, "one session at a time")
    }

    private object Silent : Feedback {
        override fun prepare() = Unit
        override fun tick(sound: Boolean, haptic: Boolean, strength: Float) = Unit
        override fun press(sound: Boolean, haptic: Boolean, center: Boolean) = Unit
        override fun release(haptic: Boolean) = Unit
    }

    private object NoFiles : FilePicker {
        override suspend fun pick(kind: PickKind, multiple: Boolean) = emptyList<PickedFile>()
    }
}

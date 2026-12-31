package app.studypod.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {
    private val storage = Storage(FakeFileSystem(), ROOT)
    private val library = LibraryRepository(storage).apply { addTracks(listOf(track("a"))) }
    private val engine = FakeEngine()
    private val blocker = FakeBlocker()
    private lateinit var player: PlayerController
    private var otherPauses = 0

    private fun TestScope.manager(blocker: AppBlocker = this@SessionManagerTest.blocker): SessionManager {
        player = PlayerController(
            engine, library, storage, ROOT / "ambient", { it.name }, backgroundScope, StandardTestDispatcher(testScheduler),
        )
        return SessionManager(storage, player, blocker, backgroundScope, StudyLog(storage), { otherPauses++ }) { currentTime }
    }

    private fun SessionManager.startWithMusic(minutes: Int) = start(minutes) { player.playTracks(library.library.value.tracks) }

    @Test
    fun runsToTheEndThenUnlocksAndStopsTheMusic() = runTest {
        val session = manager()
        session.startWithMusic(25)
        runCurrent()
        assertEquals(25 * 60_000L, blocker.blockedUntil)
        assertTrue(engine.playing)
        advanceTimeBy(24 * 60_000L)
        runCurrent()
        assertEquals(60_000L, assertIs<SessionState.Running>(session.state.value).remainingMs, "remaining")
        advanceTimeBy(61_000L)
        assertEquals(SessionState.Finished(25, completed = true), session.state.value)
        assertNull(blocker.blockedUntil)
        assertEquals(false, engine.playing)
    }

    @Test
    fun fadesOutDuringTheLastSeconds() = runTest {
        val session = manager()
        player.setVolume(1f)
        session.startWithMusic(15)
        advanceTimeBy(15 * 60_000L - 4_000L)
        assertTrue(engine.loudness in 0.4f..0.6f, "volume was ${engine.loudness}")
        advanceTimeBy(5_000)
        assertEquals(1f, engine.loudness)
    }

    @Test
    fun stoppingEarlyTakesTenSecondsAndCanBeUndone() = runTest {
        val session = manager()
        session.startWithMusic(45)
        advanceTimeBy(5 * 60_000L)
        session.requestStop()
        advanceTimeBy(9_000)
        session.cancelStop()
        advanceTimeBy(60_000)
        assertNull(assertIs<SessionState.Running>(session.state.value).stoppingIn)
        session.requestStop()
        advanceTimeBy(10_500)
        assertEquals(SessionState.Finished(6, completed = false), session.state.value)
        assertNull(blocker.blockedUntil)
    }

    @Test
    fun keepsTheLengthInsideTheLimits() = runTest {
        val session = manager()
        session.startWithMusic(5)
        assertEquals(SessionManager.MIN_MINUTES, assertIs<SessionState.Running>(session.state.value).session.minutes)
    }

    @Test
    fun runsWithoutLockWhenPermissionIsMissing() = runTest {
        val session = manager(FakeBlocker(ready = false))
        session.startWithMusic(25)
        assertEquals(false, assertIs<SessionState.Running>(session.state.value).session.locked)
    }

    @Test
    fun continuesAfterTheAppWasClosed() = runTest {
        manager().startWithMusic(30)
        advanceTimeBy(10 * 60_000L)
        blocker.blockedUntil = null
        val reopened = manager()
        reopened.restore()
        assertEquals(20 * 60_000L, assertIs<SessionState.Running>(reopened.state.value).remainingMs)
        assertEquals(30 * 60_000L, blocker.blockedUntil)
    }

    @Test
    fun showsNoLockWhenThePhoneRefusesAndTriesAgainLater() = runTest {
        manager().startWithMusic(30)
        blocker.refuses = true
        val reopened = manager()
        reopened.restore()
        assertEquals(false, assertIs<SessionState.Running>(reopened.state.value).session.locked)
        blocker.refuses = false
        reopened.ensureBlocked()
        assertEquals(true, assertIs<SessionState.Running>(reopened.state.value).session.locked)
    }

    @Test
    fun everySessionLeavesAStubExceptOneGivenUpAtOnce() = runTest {
        val session = manager()
        session.startWithMusic(25)
        advanceTimeBy(26 * 60_000L)
        session.dismissResult()
        session.startWithMusic(45)
        advanceTimeBy(10 * 60_000L)
        session.requestStop()
        advanceTimeBy(11_000)
        session.dismissResult()
        session.startWithMusic(45)
        session.requestStop()
        advanceTimeBy(11_000)
        val stubs = StudyLog(storage).stubs.value
        assertEquals(listOf(25 to true, 10 to false), stubs.map { it.minutes to it.completed })
        assertEquals(25 * 60_000L, stubs.first().endedAt)
    }

    @Test
    fun aSessionThatEndedWhileClosedKeepsItsOwnTime() = runTest {
        storage.write("session.json", StudySession.serializer(), StudySession(-2_000_000, -500_000, 25, locked = true))
        manager().restore()
        assertEquals(-500_000, StudyLog(storage).stubs.value.single().endedAt)
    }

    @Test
    fun theDayOfAStubFollowsTheClockOfTheUser() {
        val hour = 3_600_000L
        val saigon = { _: Long -> 7 * hour }
        // 16:30 and 17:30 UTC are 23:30 and 0:30 in Saigon.
        val late = TicketStub(16 * hour + hour / 2, 25, true)
        val early = TicketStub(17 * hour + hour / 2, 25, true)
        assertEquals(listOf(early), listOf(late, early).onDayOf(20 * hour, saigon))
        assertEquals(listOf(late, early), listOf(late, early).onDayOf(20 * hour) { 0 })
    }

    @Test
    fun nothingStaysBlockedWithoutASession() = runTest {
        blocker.blockedUntil = 99
        manager().restore()
        assertNull(blocker.blockedUntil)
    }

    @Test
    fun reportsASessionThatEndedWhileTheAppWasClosed() = runTest {
        storage.write("session.json", StudySession.serializer(), StudySession(-2_000_000, -500_000, 25, locked = true))
        val reopened = manager()
        reopened.restore()
        assertEquals(SessionState.Finished(25, completed = true), reopened.state.value)
        val again = manager()
        again.restore()
        assertEquals(SessionState.Idle, again.state.value)
    }

    @Test
    fun anotherAppsMusicIsPausedAtTheEndButNotAfterAnOldSession() = runTest {
        val session = manager()
        session.start(15, StudySource.OtherApp("b", "B")) {}
        advanceTimeBy(5 * 60_000L)
        assertEquals("b", manager().apply { restore() }.let { assertIs<SessionState.Running>(it.state.value).session.otherMusic?.id }, "kept over a restart")
        assertEquals(0, otherPauses)
        advanceTimeBy(11 * 60_000L)
        assertTrue(otherPauses > 0)
        assertEquals(false, engine.playing)

        val late = StudySession(0, 1_000, 15, locked = false, otherMusic = StudySource.OtherApp("b"))
        storage.write("session.json", StudySession.serializer(), late)
        otherPauses = 0
        manager().restore()
        assertEquals(0, otherPauses, "long over")
    }

    @Test
    fun nothingIsLockedWhenTheMusicAppIsTheOnlyChosenOne() = runTest {
        blocker.ids = setOf("b")
        blocker.selectedCount.value = 1
        val session = manager()
        session.start(15, StudySource.OtherApp("b", "B")) {}
        assertEquals(false, assertIs<SessionState.Running>(session.state.value).session.locked)
        assertNull(blocker.blockedUntil)
    }
}

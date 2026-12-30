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

    private fun TestScope.manager(blocker: AppBlocker = this@SessionManagerTest.blocker): SessionManager {
        player = PlayerController(
            engine, library, storage, ROOT / "ambient", { it.name }, backgroundScope, StandardTestDispatcher(testScheduler),
        )
        return SessionManager(storage, player, blocker, backgroundScope) { currentTime }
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
}

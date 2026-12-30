package app.studypod.core

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okio.fakefilesystem.FakeFileSystem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerControllerTest {
    private val storage = Storage(FakeFileSystem(), ROOT)
    private val library = LibraryRepository(storage).apply { addTracks(listOf("a", "b", "c", "d").map { track(it) }) }
    private val engine = FakeEngine()

    private fun TestScope.player() = PlayerController(
        engine, library, storage, ROOT / "ambient", { it.name }, backgroundScope, StandardTestDispatcher(testScheduler), Random(1),
    )

    private val tracks get() = library.library.value.tracks
    private val lastFile get() = engine.loaded.last().path.name

    @Test
    fun goesToTheNextSongAndWrapsAround() = runTest {
        val player = player()
        player.playTracks(tracks, 2)
        runCurrent()
        assertEquals("c.mp3", lastFile)
        player.onEnded()
        runCurrent()
        assertEquals("d.mp3", lastFile)
        player.onEnded()
        runCurrent()
        assertEquals("a.mp3", lastFile)
    }

    @Test
    fun stopsAtTheEndWithoutRepeat() = runTest {
        val player = player()
        player.restore(1f, false, RepeatMode.Off)
        player.playTracks(tracks, 3)
        runCurrent()
        player.onEnded()
        runCurrent()
        assertFalse(player.state.value.playing)
        assertEquals(1, engine.loaded.size)
    }

    @Test
    fun sessionNeverRunsOutOfMusic() = runTest {
        val player = player()
        player.restore(1f, false, RepeatMode.Off)
        player.endless = true
        player.playTracks(tracks, 3)
        runCurrent()
        player.onEnded()
        runCurrent()
        assertEquals("a.mp3", lastFile)
        assertTrue(player.state.value.playing)
    }

    @Test
    fun previousFirstRestartsTheSong() = runTest {
        val player = player()
        player.playTracks(tracks, 1)
        runCurrent()
        engine.positionMs = 50_000
        player.previous()
        runCurrent()
        assertEquals(0, engine.positionMs)
        assertEquals("b.mp3", lastFile)
        player.previous()
        runCurrent()
        assertEquals("a.mp3", lastFile)
    }

    @Test
    fun shuffleKeepsTheCurrentSongAndEverySongOnce() = runTest {
        val player = player()
        player.playTracks(tracks, 2)
        runCurrent()
        val current = player.state.value.current
        player.setShuffle(true)
        assertEquals(current, player.state.value.current)
        assertEquals(4, player.state.value.queue.toSet().size)
        player.setShuffle(false)
        assertEquals(current, player.state.value.current)
        assertEquals(tracks.map { QueueItem.Song(it.id) }, player.state.value.queue)
    }

    @Test
    fun skipsBrokenFilesButGivesUpWhenAllFail() = runTest {
        val player = player()
        engine.broken = true
        player.playTracks(tracks)
        runCurrent()
        assertEquals(tracks.size, engine.loaded.size)
        assertEquals("broken", player.state.value.error)
        assertFalse(player.state.value.playing)
        engine.broken = false
        player.next()
        runCurrent()
        assertNull(player.state.value.error)
        assertTrue(player.state.value.playing)
    }

    @Test
    fun pressingKeysWhileASoundIsMadeIsSafe() = runTest {
        val player = player()
        player.playSound(Ambient.Rain)
        player.next()
        player.togglePlay()
        assertEquals(0, engine.loaded.size)
        runCurrent()
        assertEquals(1, engine.loaded.size)
        assertFalse(engine.playing)
        player.togglePlay()
        assertTrue(engine.playing)
    }

    @Test
    fun pausingWhileASoundIsMadeKeepsItSilent() = runTest {
        val player = player()
        player.playSound(Ambient.Brown)
        player.pause()
        runCurrent()
        assertFalse(engine.playing)
    }

    @Test
    fun deletingTheCurrentSongMovesOn() = runTest {
        val player = player()
        player.playTracks(tracks, 3)
        runCurrent()
        player.forget("d")
        runCurrent()
        assertEquals("a.mp3", lastFile)
        listOf("a", "b", "c").forEach(player::forget)
        runCurrent()
        assertNull(player.state.value.current)
        assertFalse(engine.playing)
    }

    @Test
    fun fadeDoesNotChangeTheVolumeTheUserChose() = runTest {
        val player = player()
        player.setVolume(0.5f)
        player.setFade(0.5f)
        assertEquals(0.125f, engine.loudness)
        assertEquals(0.5f, player.state.value.volume)
    }
}

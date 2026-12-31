package app.studypod.core

import app.studypod.design.Occasion
import app.studypod.design.SkinPresets
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.fakefilesystem.FakeFileSystem
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StorageTest {
    private val fs = FakeFileSystem()
    private val storage = Storage(fs, ROOT)
    private var today = Occasion.Summer.preset.skin

    @Test
    fun keepsLibraryAndDesignAfterRestart() {
        val library = LibraryRepository(storage)
        library.addTracks(listOf(track("b", "Bê"), track("a", "An")))
        val list = library.createPlaylist(" Ôn thi ")
        listOf("a", "b").forEach { library.setInPlaylist(list.id, it, true) }
        library.moveInPlaylist(list.id, 1, 0)
        val settings = SettingsRepository(storage) { today }
        settings.update { it.copy(studySource = StudySource.FromPlaylist(list.id), studyMinutes = 60) }
        settings.previewSkin(SkinPresets[3].skin)
        settings.saveSkin()

        val again = LibraryRepository(storage).library.value
        assertEquals(listOf("An", "Bê"), again.tracks.map { it.title })
        assertEquals(listOf("b", "a"), again.playlists.single().trackIds)
        assertEquals("Ôn thi", again.playlists.single().name)
        val restored = SettingsRepository(storage) { today }
        assertEquals(StudySource.FromPlaylist(list.id), restored.settings.value.studySource)
        assertEquals(SkinPresets[3].skin, restored.skin.value)
    }

    @Test
    fun keepsADamagedFileInsteadOfOverwritingIt() {
        fs.write(ROOT / "library.json") { writeUtf8("{ half a docu") }
        val library = LibraryRepository(storage)
        assertEquals(0, library.library.value.tracks.size)
        assertTrue(fs.exists(ROOT / "library.json.damaged"))
    }

    @Test
    fun deletesACoverOnlyWhenNoSongUsesIt() {
        val library = LibraryRepository(storage)
        val cover = library.saveArtwork(byteArrayOf(1, 2, 3))!!
        library.addTracks(listOf(track("a").copy(artFile = cover), track("b").copy(artFile = cover)))
        library.deleteTrack("a")
        assertTrue(fs.exists(storage.artDir / cover))
        library.setArtwork("b", null)
        assertFalse(fs.exists(storage.artDir / cover))
    }

    @Test
    fun aFullPhoneDoesNotCloseTheApp() {
        val full = object : ForwardingFileSystem(fs) {
            var isFull = false
            override fun sink(file: Path, mustCreate: Boolean) = if (isFull) throw IOException("full") else super.sink(file, mustCreate)
        }
        val storage = Storage(full, ROOT)
        val settings = SettingsRepository(storage) { today }
        full.isFull = true
        settings.update { it.copy(studyMinutes = 90) }
        assertEquals(90, settings.settings.value.studyMinutes)
        assertTrue(storage.failed.value)
        full.isFull = false
        settings.update { it.copy(studyMinutes = 45) }
        assertFalse(storage.failed.value)
    }

    @Test
    fun removesPhotosOfStickersThatAreGone() {
        val settings = SettingsRepository(storage) { today }
        val photo = settings.addPhoto(byteArrayOf(1))!!
        settings.saveSkin()
        assertTrue(fs.exists(settings.photoPath(photo)))
        settings.removeUnusedPhotos()
        assertFalse(fs.exists(settings.photoPath(photo)))
    }

    @Test
    fun backgroundSoundsRepeatWithoutAClick() {
        Ambient.entries.forEach { ambient ->
            val samples = AmbientSynth.render(ambient)
            assertEquals(AmbientSynth.SECONDS * AmbientSynth.SAMPLE_RATE, samples.size)
            assertTrue(samples.all { it in -1f..1f })
            val steps = FloatArray(samples.size - 1) { abs(samples[it + 1] - samples[it]) }
            val typical = sqrt(steps.sumOf { (it * it).toDouble() } / steps.size).toFloat()
            assertTrue(abs(samples.first() - samples.last()) < typical * 5, "$ambient jumps at the loop point")
        }
    }

    @Test
    fun thePlayerFollowsTheSeasonUntilTheUserChooses() {
        val settings = SettingsRepository(storage) { today }
        today = Occasion.Autumn.preset.skin
        settings.refreshSeason()
        assertEquals(today, settings.skin.value)
        // Looking into the workshop without changing anything must not freeze the season.
        settings.saveSkin()
        today = Occasion.Winter.preset.skin
        assertEquals(today, SettingsRepository(storage) { today }.skin.value)

        val own = SkinPresets[2].skin
        settings.previewSkin(own)
        settings.saveSkin()
        settings.refreshSeason()
        assertEquals(own, settings.skin.value)
        val reopened = SettingsRepository(storage) { today }
        assertEquals(own, reopened.skin.value)
        reopened.followSeason()
        reopened.saveSkin()
        assertTrue(SettingsRepository(storage) { today }.followsSeason.value)
    }
}

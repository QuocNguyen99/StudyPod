package app.studypod.core

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.decodeBase64
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ImporterTest {
    private val fs = FakeFileSystem()
    private val storage = Storage(fs, ROOT)
    private val library = LibraryRepository(storage)
    private val inbox = "/inbox".toPath().also(fs::createDirectories)

    private fun picked(name: String, content: String = "song"): PickedFile {
        fs.write(inbox / name) { writeUtf8(content) }
        return PickedFile(inbox / name, name)
    }

    private fun TestScope.importer() = Importer(storage, library, FakeInspector(fs), { 5L }, StandardTestDispatcher(testScheduler))

    @Test
    fun readsArtistAndTitleFromTheFileName() {
        assertEquals("Mây Thấp" to "Chiều mưa", Importer.guessFromName("Mây Thấp - Chiều mưa.mp3"))
        assertEquals("" to "ghi am 01", Importer.guessFromName("ghi_am_01.m4a"))
        assertEquals("" to "A -", Importer.guessFromName("A - .mp3"))
    }

    @Test
    fun addsGoodFilesAndReportsTheRest() = runTest {
        val report = importer().import(listOf(picked("A - B.mp3"), picked("bad.flac", "broken"), picked("note.txt")))
        assertEquals(1, report.added)
        assertEquals(listOf("bad.flac", "note.txt"), report.skipped)
        val track = library.library.value.tracks.single()
        assertEquals("B", track.title)
        assertTrue(fs.exists(library.mediaPath(track)))
        // Nothing may be left behind, neither the picked copies nor the rejected file.
        assertEquals(1, fs.list(storage.mediaDir).size)
        assertEquals(0, fs.list(inbox).size)
    }

    @Test
    fun readsSongsInsideAZipWithoutTrustingTheirPaths() = runTest {
        fs.write(inbox / "album.zip") { write(ZIP.decodeBase64()!!) }
        val report = importer().import(listOf(PickedFile(inbox / "album.zip", "album.zip")))
        assertEquals(2, report.added)
        assertFalse(fs.exists("/evil.mp3".toPath()))
        assertEquals(2, fs.list(storage.mediaDir).size)
    }

    @Test
    fun reportsADamagedZip() = runTest {
        assertEquals(listOf("x.zip"), importer().import(listOf(picked("x.zip", "not a zip"))).skipped)
    }

    private companion object {
        /** Holds "CD/A - One.mp3", "../../evil.mp3", "cover.txt" and "__MACOSX/CD/._One.mp3". */
        const val ZIP =
            "UEsDBBQAAAAIAAAAIVyrhBJECQAAAA4AAAAOAAAAQ0QvQSAtIE9uZS5tcDMrzs9LVyiGEQBQSwMEFAAAAAgAAAAhXKuEEkQJAAAADgAAAA4AAA" +
            "AuLi8uLi9ldmlsLm1wMyvOz0tXKIYRAFBLAwQUAAAACAAAACFcq4QSRAkAAAAOAAAACQAAAGNvdmVyLnR4dCvOz0tXKIYRAFBLAwQUAAAACAAA" +
            "ACFcq4QSRAkAAAAOAAAAFQAAAF9fTUFDT1NYL0NELy5fT25lLm1wMyvOz0tXKIYRAFBLAQIUABQAAAAIAAAAIVyrhBJECQAAAA4AAAAOAAAAAA" +
            "AAAAAAAACAAQAAAABDRC9BIC0gT25lLm1wM1BLAQIUABQAAAAIAAAAIVyrhBJECQAAAA4AAAAOAAAAAAAAAAAAAACAATUAAAAuLi8uLi9ldmls" +
            "Lm1wM1BLAQIUABQAAAAIAAAAIVyrhBJECQAAAA4AAAAJAAAAAAAAAAAAAACAAWoAAABjb3Zlci50eHRQSwECFAAUAAAACAAAACFcq4QSRAkAAA" +
            "AOAAAAFQAAAAAAAAAAAAAAgAGaAAAAX19NQUNPU1gvQ0QvLl9PbmUubXAzUEsFBgAAAAAEAAQA8gAAANYAAAAAAA=="
    }
}

package app.studypod.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.openZip
import okio.use

data class ImportProgress(val done: Int, val total: Int)

data class ImportReport(val added: Int, val skipped: List<String>)

/** Copies the chosen songs, and songs inside zip files, into the library. */
class Importer(
    private val storage: Storage,
    private val repository: LibraryRepository,
    private val inspector: MediaInspector,
    private val now: () -> Long,
    private val io: CoroutineDispatcher,
) {
    private val _progress = MutableStateFlow<ImportProgress?>(null)
    val progress: StateFlow<ImportProgress?> = _progress.asStateFlow()

    private class Source(val fs: FileSystem, val path: Path, val name: String)

    suspend fun import(files: List<PickedFile>, playlistId: String? = null): ImportReport {
        val skipped = mutableListOf<String>()
        val tracks = mutableListOf<Track>()
        try {
            withContext(io) {
                val sources = files.flatMap { expand(it, skipped) }
                sources.forEachIndexed { index, source ->
                    _progress.value = ImportProgress(index, sources.size)
                    val track = importOne(source)
                    if (track == null) skipped += source.name else tracks += track
                }
                files.forEach { storage.delete(it.path) }
            }
            if (tracks.isNotEmpty()) repository.addTracks(tracks, playlistId)
        } finally {
            _progress.value = null
        }
        return ImportReport(tracks.size, skipped)
    }

    private fun expand(file: PickedFile, skipped: MutableList<String>): List<Source> {
        if (extensionOf(file.name) != "zip") return listOf(Source(storage.fs, file.path, file.name))
        return try {
            val zip = storage.fs.openZip(file.path)
            zip.listRecursively("/".toPath())
                .filter { "__MACOSX" !in it.segments && !it.name.startsWith(".") }
                .filter { extensionOf(it.name) in AUDIO_EXTENSIONS }
                .map { Source(zip, it, it.name) }
                .toList()
                .also { if (it.isEmpty()) skipped += file.name }
        } catch (_: IOException) {
            skipped += file.name
            emptyList()
        }
    }

    private suspend fun importOne(source: Source): Track? {
        val extension = extensionOf(source.name)
        if (extension !in AUDIO_EXTENSIONS) return null
        val id = newId()
        // The original name is never used as a path, so a zip cannot write outside the media folder.
        val target = storage.mediaDir / "$id.$extension"
        return try {
            source.fs.source(source.path).use { input -> storage.fs.write(target) { writeAll(input) } }
            val info = inspector.inspect(target)
            if (info == null) {
                storage.delete(target)
                return null
            }
            val guess = guessFromName(source.name)
            Track(
                id = id,
                title = info.title?.trim().orEmpty().ifBlank { guess.second },
                artist = info.artist?.trim().orEmpty().ifBlank { guess.first },
                album = info.album?.trim().orEmpty(),
                durationMs = info.durationMs,
                fileName = target.name,
                artFile = info.artwork?.let(repository::saveArtwork),
                addedAt = now(),
            )
        } catch (_: IOException) {
            storage.delete(target)
            null
        }
    }

    companion object {
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "wav")

        fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase()

        /** "Artist - Title.mp3" is the usual name of a file without tags. Returns artist and title. */
        fun guessFromName(name: String): Pair<String, String> {
            val base = name.substringBeforeLast('.').replace('_', ' ').trim()
            val parts = base.split(" - ", limit = 2)
            return if (parts.size == 2 && parts.all { it.isNotBlank() }) {
                parts[0].trim() to parts[1].trim()
            } else {
                "" to base
            }
        }
    }
}

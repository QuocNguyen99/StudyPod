package app.studypod.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okio.Path
import kotlin.random.Random

internal fun newId(): String = Random.nextLong().toULong().toString(16).padStart(16, '0')

class LibraryRepository(private val storage: Storage) {
    private val _library = MutableStateFlow(storage.read(FILE, Library.serializer()) ?: Library())
    val library: StateFlow<Library> = _library.asStateFlow()

    fun mediaPath(track: Track): Path = storage.mediaDir / track.fileName
    fun artPath(track: Track): Path? = track.artFile?.let { storage.artDir / it }

    fun addTracks(tracks: List<Track>, playlistId: String? = null) = update { library ->
        library.copy(
            tracks = (library.tracks + tracks).sortedBy { it.title.lowercase() },
            playlists = library.playlists.map { list ->
                if (list.id == playlistId) list.copy(trackIds = list.trackIds + tracks.map { it.id }) else list
            },
        )
    }

    fun edit(trackId: String, title: String, artist: String, album: String) = update { library ->
        library.copy(
            tracks = library.tracks.map {
                if (it.id == trackId) {
                    it.copy(title = title.trim().ifBlank { it.title }, artist = artist.trim(), album = album.trim())
                } else {
                    it
                }
            }.sortedBy { it.title.lowercase() },
        )
    }

    fun setArtwork(trackId: String, bytes: ByteArray?) {
        val old = _library.value.tracks.find { it.id == trackId } ?: return
        val file = bytes?.let { saveArtwork(it) ?: return }
        update { library ->
            library.copy(tracks = library.tracks.map { if (it.id == trackId) it.copy(artFile = file) else it })
        }
        releaseArtwork(old.artFile)
    }

    fun deleteTrack(trackId: String) {
        val track = _library.value.tracks.find { it.id == trackId } ?: return
        update { library ->
            library.copy(
                tracks = library.tracks.filterNot { it.id == trackId },
                playlists = library.playlists.map { it.copy(trackIds = it.trackIds - trackId) },
            )
        }
        storage.delete(mediaPath(track))
        releaseArtwork(track.artFile)
    }

    fun createPlaylist(name: String): Playlist {
        val playlist = Playlist(newId(), name.trim())
        update { it.copy(playlists = (it.playlists + playlist).sortedBy { p -> p.name.lowercase() }) }
        return playlist
    }

    fun renamePlaylist(id: String, name: String) {
        if (name.isBlank()) return
        update { library ->
            library.copy(playlists = library.playlists.map { if (it.id == id) it.copy(name = name.trim()) else it })
        }
    }

    fun deletePlaylist(id: String) = update { library ->
        library.copy(playlists = library.playlists.filterNot { it.id == id })
    }

    fun setInPlaylist(playlistId: String, trackId: String, included: Boolean) = update { library ->
        library.copy(
            playlists = library.playlists.map { list ->
                when {
                    list.id != playlistId -> list
                    included && trackId !in list.trackIds -> list.copy(trackIds = list.trackIds + trackId)
                    !included -> list.copy(trackIds = list.trackIds - trackId)
                    else -> list
                }
            },
        )
    }

    fun moveInPlaylist(playlistId: String, from: Int, to: Int) = update { library ->
        library.copy(
            playlists = library.playlists.map { list ->
                if (list.id != playlistId || from !in list.trackIds.indices || to !in list.trackIds.indices) {
                    list
                } else {
                    list.copy(trackIds = list.trackIds.toMutableList().apply { add(to, removeAt(from)) })
                }
            },
        )
    }

    /** Songs of one album usually carry the same picture, so identical bytes share one file. Null when it cannot be saved. */
    fun saveArtwork(bytes: ByteArray): String? {
        val name = okio.Buffer().write(bytes).sha1().hex() + ".img"
        val target = storage.artDir / name
        return name.takeIf { storage.fs.exists(target) || storage.writeBytes(target, bytes) }
    }

    private fun releaseArtwork(file: String?) {
        if (file == null || _library.value.tracks.any { it.artFile == file }) return
        storage.delete(storage.artDir / file)
    }

    private fun update(change: (Library) -> Library) {
        val next = change(_library.value)
        storage.write(FILE, Library.serializer(), next)
        _library.value = next
    }

    private companion object {
        const val FILE = "library.json"
    }
}

package app.studypod.core

import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String = "",
    val durationMs: Long = 0,
    /** File name inside the media folder. Relative, because iOS moves the app container on update. */
    val fileName: String,
    /** File name inside the art folder, or null when the track has no cover. */
    val artFile: String? = null,
    val addedAt: Long = 0,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList(),
)

@Serializable
data class Library(
    val tracks: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
) {
    val artists: List<String>
        get() = tracks.map { it.artist }.filter { it.isNotBlank() }.distinct().sortedBy { it.lowercase() }

    val albums: List<String>
        get() = tracks.map { it.album }.filter { it.isNotBlank() }.distinct().sortedBy { it.lowercase() }

    fun tracksOf(playlist: Playlist): List<Track> {
        val byId = tracks.associateBy { it.id }
        return playlist.trackIds.mapNotNull { byId[it] }
    }
}

/** Looping background sounds that the app generates itself, so a session works with an empty library. */
@Serializable
enum class Ambient { Rain, Waves, Brown }

/** What plays during a study session. */
@Serializable
sealed interface StudySource {
    @Serializable
    data class Sound(val ambient: Ambient) : StudySource

    @Serializable
    data class FromPlaylist(val playlistId: String) : StudySource

    @Serializable
    data object AllSongs : StudySource

    /** The user's own music app plays, and StudyPod stays silent. [id] is null when the app is not known. */
    @Serializable
    data class OtherApp(val id: String? = null, val name: String = "") : StudySource
}

@Serializable
data class Settings(
    val studyMinutes: Int = 25,
    val studySource: StudySource = StudySource.Sound(Ambient.Rain),
    val volume: Float = 0.8f,
    val clickSound: Boolean = true,
    val haptics: Boolean = true,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.All,
)

@Serializable
enum class RepeatMode { Off, All, One }

/** What is left of a ticket after its session. */
@Serializable
data class TicketStub(val endedAt: Long, val minutes: Int, val completed: Boolean)

@Serializable
data class StudySession(
    val startedAt: Long,
    val endsAt: Long,
    val minutes: Int,
    val locked: Boolean,
    /** Set when the music comes from another app, which then is never blocked. */
    val otherMusic: StudySource.OtherApp? = null,
)

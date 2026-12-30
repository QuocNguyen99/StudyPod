package app.studypod.android

import android.media.MediaMetadataRetriever
import app.studypod.core.MediaInfo
import app.studypod.core.MediaInspector
import okio.Path

class AndroidMediaInspector : MediaInspector {
    override suspend fun inspect(path: Path): MediaInfo? {
        val reader = MediaMetadataRetriever()
        return try {
            reader.setDataSource(path.toString())
            val duration = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0
            if (reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) != "yes" || duration <= 0) return null
            MediaInfo(
                title = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
                artist = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                album = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM),
                durationMs = duration,
                artwork = reader.embeddedPicture,
            )
        } catch (_: RuntimeException) {
            // setDataSource throws this for anything it does not recognise as media.
            null
        } finally {
            reader.release()
        }
    }
}

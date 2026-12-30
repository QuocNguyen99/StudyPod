package app.studypod.ios

import app.studypod.core.MediaInfo
import app.studypod.core.MediaInspector
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path
import platform.AVFoundation.AVMetadataCommonKeyAlbumName
import platform.AVFoundation.AVMetadataCommonKeyArtist
import platform.AVFoundation.AVMetadataCommonKeyArtwork
import platform.AVFoundation.AVMetadataCommonKeyTitle
import platform.AVFoundation.AVMetadataItem
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.commonKey
import platform.AVFoundation.commonMetadata
import platform.AVFoundation.dataValue
import platform.AVFoundation.stringValue

@OptIn(ExperimentalForeignApi::class)
class IosMediaInspector : MediaInspector {
    override suspend fun inspect(path: Path): MediaInfo? {
        // Opening the file as audio is the real test: an asset can be made from any file.
        val seconds = openPlayer(path)?.duration ?: return null
        if (seconds <= 0) return null
        val tags = AVURLAsset(uRL = path.toUrl(), options = null).commonMetadata.filterIsInstance<AVMetadataItem>()
        fun tag(key: String?) = tags.firstOrNull { it.commonKey == key }
        return MediaInfo(
            title = tag(AVMetadataCommonKeyTitle)?.stringValue,
            artist = tag(AVMetadataCommonKeyArtist)?.stringValue,
            album = tag(AVMetadataCommonKeyAlbumName)?.stringValue,
            durationMs = (seconds * 1000).toLong(),
            artwork = tag(AVMetadataCommonKeyArtwork)?.dataValue?.toByteArray(),
        )
    }
}

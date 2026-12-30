package app.studypod.ios

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsImageRendererFormat
import platform.UIKit.UIImage
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.toInt())
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return out
}

/** Redraws the picture so that its longer side is at most [limit] pixels. Also applies the camera rotation. */
@OptIn(ExperimentalForeignApi::class)
internal fun shrink(image: UIImage, limit: Double): UIImage {
    val (width, height) = image.size.useContents { width to height }
    val factor = minOf(1.0, limit / maxOf(width, height, 1.0))
    val size = CGSizeMake(width * factor, height * factor)
    val format = UIGraphicsImageRendererFormat.defaultFormat().apply { scale = 1.0 }
    return UIGraphicsImageRenderer(size, format).imageWithActions {
        image.drawInRect(CGRectMake(0.0, 0.0, width * factor, height * factor))
    }
}

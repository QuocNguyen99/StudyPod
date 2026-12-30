package app.studypod.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Loads pictures from the app folder, shrinks them and keeps the last few in memory. Used on the main thread. */
class PictureLoader(private val fs: FileSystem, private val io: CoroutineDispatcher) {
    private val cache = LinkedHashMap<Path, ImageBitmap>()

    fun cached(path: Path): ImageBitmap? = cache[path]

    /** Covers can be huge before they are shrunk, and the songs of an album all ask for the same one. */
    private val decoding = Semaphore(2)

    suspend fun load(path: Path): ImageBitmap? = decoding.withPermit { loadOne(path) }

    private suspend fun loadOne(path: Path): ImageBitmap? {
        cache.remove(path)?.let {
            cache[path] = it
            return it
        }
        val image = try {
            withContext(io) { shrink(fs.read(path) { readByteArray() }.decodeToImageBitmap()) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // A cover can be missing or in a format the phone does not know; the drawn cover replaces it.
            return null
        }
        cache[path] = image
        if (cache.size > LIMIT) cache.remove(cache.keys.first())
        return image
    }

    private fun shrink(image: ImageBitmap): ImageBitmap {
        val largest = maxOf(image.width, image.height)
        if (largest <= SIDE) return image
        val width = (image.width * SIDE / largest).coerceAtLeast(1)
        val height = (image.height * SIDE / largest).coerceAtLeast(1)
        val small = ImageBitmap(width, height)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(small), Size(width.toFloat(), height.toFloat())) {
            drawImage(image, dstSize = IntSize(width, height), filterQuality = FilterQuality.Medium)
        }
        return small
    }

    private companion object {
        const val SIDE = 640
        const val LIMIT = 40
    }
}

val LocalPictures = staticCompositionLocalOf<PictureLoader?> { null }

@Composable
fun rememberPicture(path: Path?): ImageBitmap? {
    val loader = LocalPictures.current
    val picture by produceState(path?.let { loader?.cached(it) }, path, loader) {
        value = path?.let { loader?.load(it) }
    }
    return picture
}

/** A cover, or a drawn one made from [seed] when the song has none. [mono] prints it in one ink. */
@Composable
fun Artwork(path: Path?, seed: String, modifier: Modifier = Modifier, mono: Color? = null) {
    val picture = rememberPicture(path)
    if (picture == null) {
        Canvas(modifier) { drawnCover(seed, mono) }
    } else {
        Image(
            bitmap = picture,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
            colorFilter = mono?.let(::inkFilter),
        )
    }
}

/** Maps black to the ink and white to transparent, as on an old one-colour display. */
private fun inkFilter(ink: Color) = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0f, 0f, 0f, 0f, ink.red * 255f,
            0f, 0f, 0f, 0f, ink.green * 255f,
            0f, 0f, 0f, 0f, ink.blue * 255f,
            -0.30f, -0.59f, -0.11f, 0f, 255f,
        ),
    ),
)

private val coverColors = listOf(
    Color(0xFFFF6B4A) to Color(0xFFFFD75E), Color(0xFF2F7BEA) to Color(0xFFBFE6FF), Color(0xFF1F7A5C) to Color(0xFFF7E08B),
    Color(0xFFE0457F) to Color(0xFFFFD0E0), Color(0xFF5B3FB8) to Color(0xFFFF9BD0), Color(0xFF23262B) to Color(0xFFFF8A3D),
    Color(0xFFF0A21C) to Color(0xFF7A2E1D), Color(0xFF17A2A8) to Color(0xFFFFF1D6),
)

private fun DrawScope.drawnCover(seed: String, mono: Color?) {
    val hash = seed.fold(7) { sum, char -> sum * 31 + char.code }
    val (base, mark) = if (mono == null) {
        coverColors[hash.mod(coverColors.size)]
    } else {
        lerp(mono, Color.White, 0.62f).copy(alpha = 0.45f) to mono
    }
    val side = size.minDimension
    drawRect(base)
    when ((hash / 8).mod(4)) {
        0 -> repeat(4) {
            drawCircle(mark, side * (0.12f + it * 0.15f), Offset(size.width * 0.5f, size.height * 0.92f), style = Stroke(side * 0.055f))
        }
        1 -> {
            drawCircle(mark, side * 0.27f, Offset(size.width * 0.62f, size.height * 0.38f))
            repeat(5) {
                val y = size.height * (0.62f + it * 0.08f)
                drawLine(mark, Offset(0f, y), Offset(size.width, y), side * (0.012f + it * 0.009f))
            }
        }
        2 -> repeat(4) { row ->
            repeat(4) { column ->
                if ((hash shr (row * 4 + column)) and 1 == 1) {
                    drawRect(mark, Offset(size.width / 4 * column, size.height / 4 * row), Size(size.width / 4 + 1, size.height / 4 + 1))
                }
            }
        }
        else -> {
            drawCircle(mark, side * 0.36f)
            drawCircle(base, side * 0.13f)
            drawCircle(mark, side * 0.035f)
        }
    }
}

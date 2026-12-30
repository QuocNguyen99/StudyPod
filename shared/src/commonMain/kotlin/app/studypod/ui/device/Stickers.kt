package app.studypod.ui.device

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.studypod.design.PlacedSticker
import app.studypod.design.drawSticker
import app.studypod.design.stickerArt
import app.studypod.ui.rememberPicture
import okio.Path
import kotlin.math.roundToInt

private val StickerSide = 62.dp
const val MIN_STICKER_SCALE = 0.4f
const val MAX_STICKER_SCALE = 3f

/**
 * The topmost sticker under a finger, or null. [at] is measured in a body of the given [body] size, which may be
 * a miniature. [reach] keeps small stickers easy to hit.
 */
internal fun stickerAt(stickers: List<PlacedSticker>, at: Offset, body: Size, reach: Float): String? {
    val half = body.width * (StickerSide / MiniWidth) / 2
    return stickers.lastOrNull {
        (Offset(it.x * body.width, it.y * body.height) - at).getDistance() <= maxOf(half * it.scale, reach)
    }?.id
}

@Composable
fun StickerLayer(stickers: List<PlacedSticker>, body: IntSize, photoPath: (String) -> Path, selected: String? = null) {
    Box(Modifier.fillMaxSize()) {
        stickers.forEach { sticker ->
            key(sticker.id) {
                StickerImage(
                    sticker, photoPath,
                    Modifier
                        .offset {
                            val half = StickerSide.toPx() / 2
                            IntOffset((sticker.x * body.width - half).roundToInt(), (sticker.y * body.height - half).roundToInt())
                        }
                        .size(StickerSide)
                        .graphicsLayer {
                            scaleX = sticker.scale
                            scaleY = sticker.scale
                            rotationZ = sticker.rotation
                        }
                        .then(if (selected == sticker.id) Modifier.selectionFrame(sticker.scale) else Modifier),
                )
            }
        }
    }
}

private fun Modifier.selectionFrame(scale: Float) = drawBehind {
    val width = 2.dp.toPx() / scale
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx() / scale, 4.dp.toPx() / scale))
    drawRoundRect(Color.White, cornerRadius = CornerRadius(8.dp.toPx() / scale), style = Stroke(width * 2))
    drawRoundRect(Color(0xFF1C2321), cornerRadius = CornerRadius(8.dp.toPx() / scale), style = Stroke(width, pathEffect = dash))
}

@Composable
fun StickerImage(sticker: PlacedSticker, photoPath: (String) -> Path, modifier: Modifier = Modifier) {
    if (sticker.photo == null) {
        val art = stickerArt(sticker.art)
        Canvas(modifier) { drawSticker(art) }
        return
    }
    val picture = rememberPicture(photoPath(sticker.photo))
    Box(modifier.padding(horizontal = 4.dp)) {
        Box(Modifier.fillMaxSize().shadow(3.dp).background(Color(0xFFFFFDF8)).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 13.dp)) {
            if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

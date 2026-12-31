package app.studypod.ui.device

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** [TapeWindow] for a pixel player, in squares of half the usual size because the reels are small. */
@Composable
internal fun PixelTape(progress: Float, angle: Float, shell: Color, label: Color, modifier: Modifier) {
    Spacer(
        modifier.drawWithCache {
            val cell = (pixelCell() / 2).coerceAtLeast(1)
            val picture = pixelArt((size.width / cell).toInt(), (size.height / cell).toInt()) { tape(progress, angle, shell, label) }
            onDrawBehind {
                drawPath(pixelRound(size, cell * 2f, 2), Color(0xFF17132A))
                drawPixels(picture, cell)
            }
        },
    )
}

private fun DrawScope.tape(progress: Float, angle: Float, shell: Color, label: Color) {
    val w = size.width.toInt()
    val h = size.height.toInt()
    val dark = Color(0xFF17132A)
    val left = w * 7 / 100
    val top = h * 14 / 100
    val wide = w - left * 2
    block(left + 2, top, wide - 4, h - top - 2, shell)
    block(left, top + 2, wide, h - top - 4, shell)
    block(left + 2, top, wide - 4, 2, lerp(shell, Color.White, 0.45f))
    block(left + 6, top + 5, wide - 12, h * 62 / 100, label)
    repeat(2) { block(left + 10, top + 8 + it * 3, wide - 20, 1, lerp(label, shell, 0.5f)) }

    val slotWidth = w * 46 / 100 / 2 * 2
    val slotHeight = h * 38 / 100 / 2 * 2
    val slotLeft = (w - slotWidth) / 2
    val slotTop = top + 5 + h * 24 / 100
    block(slotLeft, slotTop, slotWidth, slotHeight, dark)
    val hub = slotHeight / 2 - 2
    val (one, two) = reelRadii(progress, hub * 1.25f, slotHeight * 1.15f)
    val middle = slotTop + slotHeight / 2
    clipRect(slotLeft + 1f, slotTop + 1f, slotLeft + slotWidth - 1f, slotTop + slotHeight - 1f) {
        listOf(slotLeft + slotHeight * 2 / 3 to one, slotLeft + slotWidth - slotHeight * 2 / 3 to two).forEach { (x, wound) ->
            disc(x, middle, wound.roundToInt(), Color(0xFF7A4B36))
            disc(x, middle, hub, Color(0xFFF7F2E6))
            // Six teeth that jump from one frame to the next.
            repeat(6) {
                val turn = -angle * PI / 180 + it * PI / 3
                for (far in listOf(0.55f, 0.8f)) {
                    val at = Offset(floor(x + cos(turn).toFloat() * hub * far), floor(middle + sin(turn).toFloat() * hub * far))
                    drawRect(dark, at, Size(1f, 1f))
                }
            }
            disc(x, middle, (hub / 3).coerceAtLeast(1), dark)
        }
    }
}

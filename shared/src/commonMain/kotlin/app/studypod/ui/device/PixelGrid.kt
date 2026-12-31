package app.studypod.ui.device

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.studypod.design.Finish
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Whether the player around the current part has [Finish.Pixel]. */
val LocalPixelLook = staticCompositionLocalOf { false }

/** Side of one big square of a pixel player. */
private val Cell = 4.dp

/** The same in whole display pixels, so all squares come out equally large. */
internal fun Density.pixelCell(): Int = Cell.toPx().roundToInt().coerceAtLeast(1)

/** Paints a picture in which one unit is one square. Show it with [drawPixels]. */
internal fun pixelArt(columns: Int, rows: Int, draw: DrawScope.() -> Unit): ImageBitmap =
    renderOnce(Size(columns.toFloat(), rows.toFloat()), Density(1f), 1f, draw)

/** Enlarges without smoothing, which would blur the squares. */
internal fun DrawScope.drawPixels(image: ImageBitmap, cell: Int, x: Int = 0, y: Int = 0) =
    drawImage(image, dstOffset = IntOffset(x, y), dstSize = IntSize(image.width * cell, image.height * cell), filterQuality = FilterQuality.None)

internal fun DrawScope.block(x: Int, y: Int, width: Int, height: Int, color: Color) =
    drawRect(color, Offset(x.toFloat(), y.toFloat()), Size(width.toFloat(), height.toFloat()))

/** Half the width of a disc in each of its rows. The middle lies between two squares, so both halves are alike. */
private fun halfWidth(radius: Int, row: Int): Int = sqrt((radius * radius - (row + 0.5f) * (row + 0.5f)).coerceAtLeast(0f)).roundToInt()

internal fun DrawScope.disc(x: Int, y: Int, radius: Int, color: Color) {
    for (row in -radius until radius) {
        val half = halfWidth(radius, if (row < 0) -row - 1 else row)
        if (half > 0) block(x - half, y + row, half * 2, 1, color)
    }
}

/** A disc whose colour depends on the place: [color] gets the distance from the middle as shares of the radius. */
internal fun DrawScope.shadedDisc(x: Int, y: Int, radius: Int, color: (across: Float, down: Float, threshold: Float) -> Color) {
    for (row in -radius until radius) {
        val half = halfWidth(radius, if (row < 0) -row - 1 else row)
        for (column in -half until half) {
            block(x + column, y + row, 1, 1, color((column + 0.5f) / radius, (row + 0.5f) / radius, threshold(x + column, y + row)))
        }
    }
}

private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

/** Ordered dithering, the way old machines mixed two colours: from 0 to 1, different for neighbouring squares. */
internal fun threshold(x: Int, y: Int): Float = (bayer[y.mod(4) * 4 + x.mod(4)] + 0.5f) / 16

/** Draws rows of characters. A character missing in [colors] stays empty. */
internal fun DrawScope.sprite(rows: List<String>, x: Int, y: Int, colors: Map<Char, Color>, mirrored: Boolean = false) {
    rows.forEachIndexed { row, line ->
        (if (mirrored) line.reversed() else line).forEachIndexed { column, key -> colors[key]?.let { block(x + column, y + row, 1, 1, it) } }
    }
}

/** Shows a smooth drawing in squares of half the usual size, for parts with too much detail for the big ones. */
internal fun Modifier.coarse(draw: DrawScope.() -> Unit): Modifier = drawWithCache {
    val cell = (pixelCell() / 2).coerceAtLeast(1)
    val image = renderOnce(size, this, 1f / cell, draw)
    onDrawBehind { drawPixels(image, cell) }
}

/** A rectangle whose round corners are stairs of squares. */
internal fun pixelRound(size: Size, cell: Float, steps: Int): Path = Path().apply {
    val r = steps.coerceAtMost((minOf(size.width, size.height) / 2 / cell).toInt())
    val inset = List(r) { (r - halfWidth(r, r - 1 - it)) * cell }
    val (w, h) = size
    moveTo(inset.firstOrNull() ?: 0f, 0f)
    if (r == 0) lineTo(w, 0f)
    inset.forEachIndexed { i, x -> lineTo(w - x, i * cell); lineTo(w - x, (i + 1) * cell) }
    if (r == 0) lineTo(w, h)
    for (i in r - 1 downTo 0) { lineTo(w - inset[i], h - (i + 1) * cell); lineTo(w - inset[i], h - i * cell) }
    if (r == 0) lineTo(0f, h)
    inset.forEachIndexed { i, x -> lineTo(x, h - i * cell); lineTo(x, h - (i + 1) * cell) }
    for (i in r - 1 downTo 0) { lineTo(inset[i], (i + 1) * cell); lineTo(inset[i], i * cell) }
    close()
}

internal class PixelShape(private val corner: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val cell = pixelCell()
        Outline.Generic(pixelRound(size, cell.toFloat(), (corner.toPx() / cell).roundToInt()))
    }
}

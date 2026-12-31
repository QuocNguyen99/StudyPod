package app.studypod.ui.device

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.studypod.design.PodModel
import kotlin.math.roundToInt

/** Where the parts sit on the body, in pixels. The body fills the whole phone display. */
class PodLayout(
    val screen: Rect,
    val screenCorner: Float,
    /** The row of small keys between screen and wheel. */
    val keys: Rect,
    /** Four round transport keys, only on [PodModel.Brick]. */
    val transport: Rect?,
    /** Cassette window, only on [PodModel.Deck]. */
    val window: Rect?,
    val wheelCenter: Offset,
    val wheelRadius: Float,
    val buttonRadius: Float,
) {
    /** The same layout with every part on the grid of a pixel player. */
    fun onGrid(cell: Int): PodLayout {
        fun snap(value: Float) = (value / cell).roundToInt() * cell.toFloat()
        fun snap(area: Rect) = Rect(snap(area.left), snap(area.top), snap(area.right), snap(area.bottom))
        val radius = (wheelRadius / cell).toInt() * cell.toFloat()
        return PodLayout(
            snap(screen), snap(screenCorner), snap(keys), transport?.let(::snap), window?.let(::snap),
            Offset(snap(wheelCenter.x), snap(wheelCenter.y)), radius, buttonRadius * radius / wheelRadius,
        )
    }

    companion object {
        fun of(
            model: PodModel,
            width: Float,
            height: Float,
            top: Float,
            bottom: Float,
            density: Density,
        ): PodLayout = with(density) {
            // On a tablet the controls keep the size of a hand-held player.
            val column = minOf(width, 460.dp.toPx())
            val side = (width - column) / 2 + column * 0.058f
            val available = height - top - bottom
            val gap = 10.dp.toPx()
            val screenTop = top + 12.dp.toPx()
            val screenHeight = minOf(available * if (model == PodModel.Deck) 0.33f else 0.37f, column * 0.80f)
            val screen = Rect(side, screenTop, width - side, screenTop + screenHeight)

            var y = screen.bottom + gap + 4.dp.toPx()
            val window = if (model == PodModel.Deck) {
                Rect(side, y, width - side, y + minOf(available * 0.125f, 96.dp.toPx())).also { y = it.bottom + gap }
            } else {
                null
            }
            val keys = Rect(side, y, width - side, y + 44.dp.toPx())
            y = keys.bottom + gap
            val transport = if (model == PodModel.Brick) {
                Rect(side, y, width - side, y + 58.dp.toPx()).also { y = it.bottom + gap }
            } else {
                null
            }

            val end = height - bottom - 14.dp.toPx()
            val share = when (model) {
                PodModel.Classic -> 0.385f
                PodModel.Pebble -> 0.375f
                PodModel.Brick -> 0.33f
                PodModel.Deck -> 0.345f
            }
            val radius = minOf(column * share, (end - y) / 2)
            PodLayout(
                screen = screen,
                screenCorner = when (model) {
                    PodModel.Classic -> 12.dp.toPx()
                    PodModel.Pebble -> 44.dp.toPx()
                    PodModel.Brick -> 5.dp.toPx()
                    PodModel.Deck -> 9.dp.toPx()
                },
                keys = keys,
                transport = transport,
                window = window,
                wheelCenter = Offset(width / 2, y + (end - y) / 2),
                wheelRadius = radius,
                buttonRadius = radius * if (model == PodModel.Pebble) 0.40f else 0.36f,
            )
        }
    }
}

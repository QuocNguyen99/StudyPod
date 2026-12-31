package app.studypod.ui.device

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.design.toColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/** What is printed on the keys of a pixel player. */
internal val pixelPrint: Map<PodKey, List<String>> = mapOf(
    PodKey.Menu to listOf("#...#.###.#..#.#.#", "##.##.#...##.#.#.#", "#.#.#.##..#.##.#.#", "#...#.#...#..#.#.#", "#...#.###.#..#.###"),
    PodKey.Next to listOf("#..#..#", "##.##.#", "#######", "##.##.#", "#..#..#"),
    PodKey.Previous to listOf("#..#..#", "#.##.##", "#######", "#.##.##", "#..#..#"),
    PodKey.PlayPause to listOf("#...#.#", "##..#.#", "###.#.#", "##..#.#", "#...#.#"),
)

/** Wheel and middle button of a pixel player. Its parts have two positions, up and down, like sprites in an old game. */
@Composable
internal fun PixelWheel(skin: Skin, motion: WheelMotion, dial: Float?, centerShare: Float, modifier: Modifier) {
    Spacer(
        modifier.drawWithCache {
            val cell = pixelCell()
            val r = (size.minDimension / 2 / cell).roundToInt()
            val middle = (r * centerShare).roundToInt()
            val rings = List(2) { down -> pixelArt(r * 2, r * 2) { pixelRing(skin, r, down == 1) } }
            val buttons = List(2) { down -> pixelArt(r * 2, r * 2) { pixelButton(skin, r, middle, down == 1) } }
            onDrawBehind {
                if (dial != null) pixelDial(dial, skin, r, cell)
                drawPixels(rings[if (motion.ringDepth > 0.4f) 1 else 0], cell)
                turningMarks(skin, r, cell, motion.spin)
                motion.finger?.let { fingerMark(it, skin, r, middle, cell) }
                if (skin.model != PodModel.Brick) pixelLabels(skin, r, cell, motion.pressed)
                drawPixels(buttons[if (motion.depth > 0.4f) 1 else 0], cell)
            }
        },
    )
}

private fun DrawScope.pixelRing(skin: Skin, r: Int, down: Boolean) {
    val face = skin.wheel.toColor()
    val rim = skin.wheelEnd.toColor()
    disc(r, r, r, lerp(rim, Color(0xFF14101F), 0.78f))
    val light = lerp(face, Color.White, if (face.luminance() > 0.3f) 0.55f else 0.16f)
    val shade = lerp(rim, Color.Black, 0.16f)
    shadedDisc(r, r, r - if (down) 2 else 1) { across, below, limit ->
        val slope = (across + below) * 0.7f + (limit - 0.5f) * 0.30f
        when {
            // While it is down the edge of the body throws a shadow on the upper side.
            down && slope < -0.84f -> lerp(face, Color.Black, 0.14f)
            slope > 0.88f -> shade
            slope > 0.42f -> rim
            !down && slope < -0.80f -> light
            else -> face
        }
    }
}

private fun DrawScope.pixelButton(skin: Skin, r: Int, radius: Int, down: Boolean) {
    val color = skin.button.toColor()
    val edge = lerp(color, Color(0xFF14101F), 0.78f)
    if (!down) disc(r, r + 1, radius, Color.Black.copy(alpha = 0.28f))
    disc(r, r, radius, edge)
    shadedDisc(r, r, radius - 1) { across, below, limit ->
        val slope = (across + below) * 0.7f + (limit - 0.5f) * 0.30f
        when {
            down && slope < -0.50f -> lerp(color, Color.Black, 0.42f)
            down -> lerp(color, Color.Black, 0.12f)
            slope > 0.55f -> lerp(color, Color.Black, 0.24f)
            slope < -0.62f -> lerp(color, Color.White, 0.55f)
            else -> color
        }
    }
    if (!down) block(r - radius / 2, r - radius / 2, 2, 2, Color.White.copy(alpha = 0.8f))
}

private fun DrawScope.square(x: Int, y: Int, cell: Int, color: Color) =
    drawRect(color, Offset((x * cell).toFloat(), (y * cell).toFloat()), Size(cell.toFloat(), cell.toFloat()))

/** The square that lies [distance] from the middle in the given direction. */
private fun around(r: Int, angle: Double, distance: Float): Pair<Int, Int> =
    floor(r + cos(angle) * distance).toInt() to floor(r + sin(angle) * distance).toInt()

/** The marks that show the wheel turning, for the bodies whose smooth wheel has them too. */
private fun DrawScope.turningMarks(skin: Skin, r: Int, cell: Int, spin: Float) {
    val turn = spin * PI / 180
    val dark = Color.Black.copy(alpha = 0.28f)
    when (skin.model) {
        PodModel.Classic -> Unit
        PodModel.Pebble -> repeat(20) {
            val (x, y) = around(r, turn + 2 * PI * it / 20, r * 0.91f)
            square(x, y, cell, dark)
        }
        PodModel.Brick -> {
            val (x, y) = around(r, turn - PI / 2, r * 0.66f)
            for (row in -2..2) for (column in -2..2) {
                if (row * row + column * column < 7) square(x + column, y + row, cell, if (row < 0) dark else Color.White.copy(alpha = 0.25f))
            }
        }
        PodModel.Deck -> repeat(36) {
            val angle = turn + 2 * PI * it / 36
            listOf(0.90f, 0.94f).forEach { share -> around(r, angle, r * share).let { (x, y) -> square(x, y, cell, dark) } }
        }
    }
}

private fun DrawScope.fingerMark(finger: Offset, skin: Skin, r: Int, middle: Int, cell: Int) {
    val way = finger - Offset(r.toFloat(), r.toFloat()) * cell.toFloat()
    val angle = atan2(way.y, way.x).toDouble()
    val (x, y) = around(r, angle, (r + middle) / 2f)
    val color = if (skin.wheel.toColor().luminance() > 0.5f) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
    for (row in -6..6) for (column in -6..6) {
        val far = row * row + column * column
        if (far < 40 && (far < 14 || (x + column + y + row) % 2 == 0)) square(x + column, y + row, cell, color)
    }
}

private fun DrawScope.pixelLabels(skin: Skin, r: Int, cell: Int, pressed: PodKey?) {
    val ink = printOn(skin.wheel.toColor())
    val away = (r * if (skin.model == PodModel.Deck) 0.66f else 0.72f).roundToInt()
    listOf(PodKey.Menu to (0 to -away), PodKey.Next to (away to 0), PodKey.Previous to (-away to 0), PodKey.PlayPause to (0 to away)).forEach { (key, at) ->
        val rows = pixelPrint.getValue(key)
        printPixels(rows, r + at.first - rows[0].length / 2, r + at.second - rows.size / 2, cell, if (pressed == key) ink.copy(alpha = 0.5f) else ink)
    }
}

internal fun DrawScope.printPixels(rows: List<String>, x: Int, y: Int, cell: Int, ink: Color) = rows.forEachIndexed { row, line ->
    line.forEachIndexed { column, key -> if (key == '#') square(x + column, y + row, cell, ink) }
}

private fun DrawScope.pixelDial(share: Float, skin: Skin, r: Int, cell: Int) {
    val (on, off) = dialColors(skin)
    val lit = litLights(share)
    repeat(LIGHTS) {
        val (x, y) = around(r, 2 * PI * (it + 0.5) / LIGHTS - PI / 2, r + 2.2f)
        square(x, y, cell, if (it < lit) on else off)
    }
}

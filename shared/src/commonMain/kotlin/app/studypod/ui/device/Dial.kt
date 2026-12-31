package app.studypod.ui.device

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import app.studypod.core.SessionManager
import app.studypod.design.Finish
import app.studypod.design.Skin
import app.studypod.design.toColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal const val LIGHTS = 60

/** Rounded up, so one light stays on until the time is really over. */
internal fun litLights(share: Float): Int {
    val lights = share.coerceIn(0f, 1f) * LIGHTS
    val whole = lights.roundToInt()
    return if (whole == 0 && lights > 0f) 1 else whole
}

/** How much tape a session of this length is wound on: never empty, full at the longest. */
internal fun tapeLength(minutes: Int): Float = 0.35f + 0.65f * minutes / SessionManager.MAX_MINUTES

private fun contrast(a: Color, b: Color): Float {
    val one = a.luminance() + 0.05f
    val two = b.luminance() + 0.05f
    return maxOf(one, two) / minOf(one, two)
}

/** Colours of a light that is on and of one that is off. */
internal fun dialColors(skin: Skin): Pair<Color, Color> {
    val body = lerp(skin.body.toColor(), skin.bodyEnd.toColor(), 0.6f)
    val print = printOn(body)
    val button = skin.button.toColor()
    // Some skins have a button close to the colour of the body, which would not show.
    return (if (contrast(button, body) > 2.4f) button else print) to print.copy(alpha = if (skin.finish == Finish.Pixel) 0.32f else 0.20f)
}

/** Sixty small lights set into the body around the wheel, like the marks of a kitchen timer. */
internal fun DrawScope.drawDial(share: Float, skin: Skin) {
    val unit = 1.dp.toPx()
    val (on, off) = dialColors(skin)
    val lit = litLights(share)
    val from = size.minDimension / 2 + 3.4f * unit
    repeat(LIGHTS) {
        val angle = 2 * PI * it / LIGHTS - PI / 2
        val way = Offset(cos(angle).toFloat(), sin(angle).toFloat())
        val to = from + (if (it % 5 == 0) 5.4f else 3.4f) * unit
        drawLine(if (it < lit) on else off, center + way * from, center + way * to, 2.6f * unit, StrokeCap.Round)
    }
}

package app.studypod.ui.device

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.studypod.design.Trim
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Decorative borders: beads run around the screen, lace and stitches follow the body. */
@Composable
fun PodTrim(trim: Trim, color: Color, layout: PodLayout, modifier: Modifier = Modifier) {
    if (trim == Trim.None) return
    val scale = LocalPaintScale.current
    if (LocalPixelLook.current) {
        Spacer(modifier.coarse { trim(trim, color, layout) })
        return
    }
    Spacer(
        modifier.drawWithCache {
            val image = renderOnce(size, this, scale) { trim(trim, color, layout) }
            onDrawBehind { drawImage(image, dstSize = IntSize(size.width.toInt(), size.height.toInt())) }
        },
    )
}

private fun DrawScope.trim(trim: Trim, color: Color, layout: PodLayout) {
    when (trim) {
        Trim.None -> Unit
        Trim.Pearls -> aroundScreen(layout, 10.5f) { at, _ -> pearl(at, color) }
        Trim.Gems -> aroundScreen(layout, 12f) { at, index -> gem(at, color, index) }
        Trim.Hearts -> aroundScreen(layout, 15f) { at, index -> heart(at, if (index % 2 == 0) color else lerp(color, Color.White, 0.55f)) }
        Trim.Lace -> lace(color)
        Trim.Stitch -> stitch(color)
    }
}

private fun DrawScope.aroundScreen(layout: PodLayout, spacing: Float, draw: DrawScope.(Offset, Int) -> Unit) {
    val out = 5.dp.toPx()
    val path = Path().apply {
        addRoundRect(RoundRect(layout.screen.inflate(out), CornerRadius(layout.screenCorner + out)))
    }
    val measure = PathMeasure().apply { setPath(path, forceClosed = true) }
    // An even number of beads that exactly closes the loop, so alternating colours never collide.
    val count = (measure.length / spacing.dp.toPx() / 2).roundToInt() * 2
    repeat(count) { draw(measure.getPosition(measure.length * it / count), it) }
}

private fun DrawScope.pearl(at: Offset, color: Color) {
    val r = 5.2.dp.toPx()
    drawCircle(Color.Black.copy(alpha = 0.22f), r, at + Offset(0.8f, 1.8f) * (r / 6))
    drawCircle(
        Brush.radialGradient(
            0f to Color.White,
            0.45f to color,
            0.85f to lerp(color, Color(0xFF9C7C8C), 0.42f),
            1f to lerp(color, Color(0xFF6E5866), 0.55f),
            center = at - Offset(r * 0.35f, r * 0.4f),
            radius = r * 1.55f,
        ),
        r,
        at,
    )
    drawCircle(Color.White.copy(alpha = 0.9f), r * 0.2f, at - Offset(r * 0.35f, r * 0.42f))
}

private fun DrawScope.gem(at: Offset, color: Color, index: Int) {
    val r = 5.4.dp.toPx()
    val tone = listOf(color, lerp(color, Color(0xFFFF9BD0), 0.5f), lerp(color, Color(0xFF9BE2FF), 0.5f))[index % 3]
    drawCircle(Color.Black.copy(alpha = 0.3f), r * 1.06f, at + Offset(0f, r * 0.25f))
    val corners = List(8) {
        val angle = PI / 4 * it + PI / 8
        at + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * r
    }
    // Each facet reflects a different amount of light.
    corners.forEachIndexed { i, corner ->
        val next = corners[(i + 1) % 8]
        val facet = Path().apply { moveTo(at.x, at.y); lineTo(corner.x, corner.y); lineTo(next.x, next.y); close() }
        val light = listOf(0.05f, 0.55f, 0.15f, 0.75f, 0.35f, 0.9f, 0.2f, 0.6f)[(i + index) % 8]
        drawPath(facet, if (light > 0.3f) lerp(tone, Color.White, light) else lerp(tone, Color(0xFF2B2A55), 0.35f - light))
    }
    drawCircle(lerp(tone, Color.White, 0.6f), r * 0.45f, at)
    drawCircle(Color.White, r * 0.16f, at - Offset(r * 0.2f, r * 0.25f))
}

private fun DrawScope.heart(at: Offset, color: Color) {
    val r = 6.2.dp.toPx()
    fun shape() = Path().apply {
        moveTo(0f, r * 0.95f)
        cubicTo(-r * 1.7f, -r * 0.2f, -r * 0.8f, -r * 1.25f, 0f, -r * 0.4f)
        cubicTo(r * 0.8f, -r * 1.25f, r * 1.7f, -r * 0.2f, 0f, r * 0.95f)
        close()
    }
    translate(at.x, at.y + r * 0.22f) { drawPath(shape(), Color.Black.copy(alpha = 0.22f)) }
    translate(at.x, at.y) {
        drawPath(shape(), Brush.verticalGradient(listOf(lerp(color, Color.White, 0.3f), color), -r, r))
        drawCircle(Color.White.copy(alpha = 0.85f), r * 0.17f, Offset(-r * 0.45f, -r * 0.35f))
    }
}

/** Two rows of scallops with small holes along the lower edge, and one row at the top. */
private fun DrawScope.lace(color: Color) {
    val unit = 1.dp.toPx()
    val count = (size.width / (27 * unit)).roundToInt()
    val step = size.width / count
    val shade = Color.Black.copy(alpha = 0.20f)
    val hole = Color.Black.copy(alpha = 0.26f)

    fun row(baseline: Float, direction: Float, radius: Float) {
        fun edge(offset: Float) = Path().apply {
            moveTo(0f, baseline + 60 * unit * -direction)
            lineTo(0f, baseline)
            repeat(count) {
                val x = it * step
                cubicTo(
                    x, baseline + direction * radius * 1.35f + offset,
                    x + step, baseline + direction * radius * 1.35f + offset,
                    x + step, baseline,
                )
            }
            lineTo(size.width, baseline + 60 * unit * -direction)
            close()
        }
        translate(0f, 1.5f * unit) { drawPath(edge(0f), shade) }
        drawPath(edge(0f), color)
        repeat(count) {
            val center = Offset(it * step + step / 2, baseline + direction * radius * 0.30f)
            drawCircle(hole, 3.1f * unit, center)
            for (n in -2..2) {
                val angle = n * 0.55f + if (direction > 0) PI.toFloat() / 2 else -PI.toFloat() / 2
                drawCircle(hole, 1.35f * unit, center + Offset(cos(angle), sin(angle)) * (7.6f * unit))
            }
        }
        repeat(count * 2) {
            drawCircle(hole, 1.7f * unit, Offset((it + 0.5f) * step / 2, baseline - direction * 7 * unit))
        }
        drawLine(
            shade, Offset(0f, baseline - direction * 13 * unit), Offset(size.width, baseline - direction * 13 * unit), 1.2f * unit,
        )
    }
    row(size.height - 24 * unit, -1f, 17 * unit)
}

private fun DrawScope.stitch(color: Color) {
    val unit = 1.dp.toPx()
    val inset = 10 * unit
    val path = Path().apply {
        addRoundRect(RoundRect(Rect(inset, inset, size.width - inset, size.height - inset), CornerRadius(46 * unit)))
    }
    val dash = PathEffect.dashPathEffect(floatArrayOf(9 * unit, 6.5f * unit))
    translate(0f, 1.4f * unit) {
        drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(2.8f * unit, cap = StrokeCap.Round, pathEffect = dash))
    }
    drawPath(path, color, style = Stroke(2.6f * unit, cap = StrokeCap.Round, pathEffect = dash))
}

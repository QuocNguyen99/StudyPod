package app.studypod.ui.device

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.design.toColor
import app.studypod.ui.PodIcon
import app.studypod.ui.drawIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The groove the wheel sits in: dark above, light below. It opens a little when the ring goes down by [depth]. */
internal fun DrawScope.groove(depth: Float) {
    val r = size.minDimension / 2
    drawCircle(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.White.copy(alpha = 0.40f))), r, center)
    if (depth > 0f) drawCircle(Color.Black.copy(alpha = 0.32f * depth), r - 1.dp.toPx(), center)
}

/** The edge of the body throws a soft shadow on a ring that is down. */
internal fun DrawScope.ringShade(depth: Float) {
    if (depth <= 0f) return
    val r = size.minDimension / 2 - 2.4.dp.toPx()
    val light = center + Offset(0f, r * 0.05f)
    drawCircle(Brush.radialGradient(0.80f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.13f * depth), center = light, radius = r * 1.05f), r, center)
}

internal fun DrawScope.ring(skin: Skin, spin: Float) {
    val r = size.minDimension / 2
    val face = skin.wheel.toColor()
    val rim = skin.wheelEnd.toColor()
    val unit = 1.dp.toPx()

    val outer = r - 2.4f * unit
    when (skin.model) {
        PodModel.Classic -> {
            drawCircle(Brush.linearGradient(listOf(face, rim), Offset(r * 0.5f, 0f), Offset(r * 1.5f, r * 2)), outer, center)
            drawCircle(Color.White.copy(alpha = 0.35f), outer - unit, center, style = Stroke(1.2f * unit))
        }
        PodModel.Pebble -> {
            // A dome: brightest where the light falls, darker towards the rim.
            drawCircle(
                Brush.radialGradient(
                    0f to lerp(face, Color.White, 0.45f), 0.55f to face, 1f to rim,
                    center = Offset(r * 0.72f, r * 0.55f), radius = r * 1.55f,
                ),
                outer, center,
            )
            rotate(spin) {
                repeat(28) {
                    val angle = 2 * PI * it / 28
                    val at = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (outer * 0.93f)
                    drawCircle(Color.Black.copy(alpha = 0.18f), 2.1f * unit, at)
                    drawCircle(Color.White.copy(alpha = 0.55f), 1.5f * unit, at + Offset(0.5f, 0.9f) * unit)
                }
            }
        }
        PodModel.Brick -> {
            drawCircle(Brush.verticalGradient(listOf(rim, face)), outer, center)
            drawCircle(Color.Black.copy(alpha = 0.10f), outer * 0.80f, center, style = Stroke(1.4f * unit))
            drawCircle(Color.White.copy(alpha = 0.35f), outer * 0.80f - 1.3f * unit, center, style = Stroke(unit))
            rotate(spin) {
                val dimple = center + Offset(0f, -outer * 0.62f)
                drawCircle(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.30f), Color.White.copy(alpha = 0.30f)), dimple.y - 11 * unit, dimple.y + 11 * unit), 11 * unit, dimple)
                drawCircle(lerp(face, Color.Black, 0.08f), 9.6f * unit, dimple)
            }
        }
        PodModel.Deck -> {
            drawCircle(Brush.linearGradient(listOf(lerp(rim, Color.White, 0.28f), rim, lerp(rim, Color.Black, 0.3f))), outer, center)
            rotate(spin) {
                repeat(72) {
                    val angle = 2 * PI * it / 72
                    val way = Offset(cos(angle).toFloat(), sin(angle).toFloat())
                    drawLine(Color.Black.copy(alpha = 0.42f), center + way * (outer * 0.90f), center + way * outer, 1.9f * unit)
                    drawLine(Color.White.copy(alpha = 0.16f), center + way * (outer * 0.90f) + Offset(unit, unit), center + way * outer + Offset(unit, unit), unit)
                }
            }
            drawCircle(Brush.linearGradient(listOf(lerp(face, Color.White, 0.12f), rim), Offset(r * 0.5f, 0f), Offset(r * 1.4f, r * 2)), outer * 0.89f, center)
        }
    }
    // Soft light across the upper left, the same direction as on the body.
    drawArc(
        Brush.sweepGradient(
            0f to Color.Transparent, 0.52f to Color.Transparent, 0.64f to Color.White.copy(alpha = 0.55f), 0.78f to Color.Transparent,
            center = center,
        ),
        180f, 100f, false,
        topLeft = Offset(outer * 0.055f + 2.4f * unit, outer * 0.055f + 2.4f * unit),
        size = Size(outer * 1.89f, outer * 1.89f),
        style = Stroke(2.6f * unit),
    )
}

internal fun DrawScope.touchGlow(at: Offset, strength: Float, skin: Skin, centerShare: Float) {
    val r = size.minDimension / 2
    val way = at - center
    val distance = way.getDistance().coerceAtLeast(1f)
    val on = center + way * (r * (1 + centerShare) / 2 / distance)
    val dark = skin.wheel.toColor().luminance() > 0.5f
    val color = if (dark) Color.Black.copy(alpha = 0.13f * strength) else Color.White.copy(alpha = 0.22f * strength)
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), on, r * 0.34f), r * 0.34f, on)
}

/** Dark print on a light wheel, light print on a dark one. */
internal fun printOn(surface: Color): Color =
    if (surface.luminance() > 0.36f) lerp(surface, Color(0xFF14161A), 0.72f) else lerp(surface, Color.White, 0.86f)

internal fun DrawScope.labels(skin: Skin, measurer: TextMeasurer, style: TextStyle, pressed: PodKey?) {
    val r = size.minDimension / 2
    val ink = printOn(skin.wheel.toColor())
    val distance = r * if (skin.model == PodModel.Deck) 0.70f else 0.76f
    val icon = r * 0.17f
    fun tint(key: PodKey) = if (pressed == key) ink.copy(alpha = 0.5f) else ink
    fun at(x: Float, y: Float) = center + Offset(x * distance - icon / 2, y * distance - icon / 2)

    val text = measurer.measure(Strings.MENU, style.copy(color = tint(PodKey.Menu), fontSize = (r * 0.095f).toSp()))
    drawText(text, topLeft = Offset(center.x - text.size.width / 2f, center.y - distance - text.size.height / 2f))
    drawIcon(PodIcon.Next, tint(PodKey.Next), at(1f, 0f), icon)
    drawIcon(PodIcon.Previous, tint(PodKey.Previous), at(-1f, 0f), icon)
    drawIcon(PodIcon.PlayPause, tint(PodKey.PlayPause), at(0f, 1f), icon)
}

/** The middle button. At [depth] 0 it stands out of the ring, at 1 it is all the way down. */
internal fun DrawScope.centerButton(skin: Skin, depth: Float, share: Float) {
    val unit = 1.dp.toPx()
    val r = size.minDimension / 2 * share
    val color = skin.button.toColor()
    val height = 1 - depth
    // The shadow on the ring gets shorter as the button goes down.
    val shade = center + Offset(0f, 4.5f * unit * height)
    drawCircle(Brush.radialGradient(0.82f to Color.Black.copy(alpha = 0.34f), 1f to Color.Transparent, center = shade, radius = r * 1.13f), r * 1.13f, shade)
    drawCircle(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.White.copy(alpha = 0.40f)), center.y - r, center.y + r), r, center)
    drawCircle(lerp(color, Color.Black, 0.72f), r - 1.2f * unit, center)

    val inner = (r - 2.4f * unit) * (1 - 0.035f * depth)
    val face = center + Offset(0f, (2.6f * depth - 1.1f) * unit)
    drawCircle(lerp(color, Color.Black, 0.45f), inner, face + Offset(0f, 2.2f * unit * height))
    val hollow = skin.model == PodModel.Classic || skin.model == PodModel.Brick
    val light = lerp(color, Color.White, 0.30f)
    val dark = lerp(color, Color.Black, 0.14f)
    drawCircle(
        Brush.verticalGradient(if (hollow) listOf(dark, light) else listOf(light, dark), face.y - inner, face.y + inner),
        inner, face,
    )
    if (!hollow) {
        drawOval(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f * height.coerceIn(0f, 1f)), Color.Transparent), face.y - inner * 0.88f, face.y - inner * 0.1f),
            topLeft = Offset(face.x - inner * 0.62f, face.y - inner * 0.88f),
            size = Size(inner * 1.24f, inner * 0.80f),
        )
    }
    // Light catches the upper edge while it stands out. Once down, the edge of the hole throws its shadow on it.
    drawArc(Color.White.copy(alpha = 0.38f * height.coerceIn(0f, 1f)), 200f, 140f, false, face - Offset(inner, inner) + Offset(unit, unit), Size(inner - unit, inner - unit) * 2f, style = Stroke(1.3f * unit))
    if (depth > 0f) {
        drawCircle(
            Brush.radialGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f * depth.coerceAtMost(1f)), center = face + Offset(0f, inner * 0.22f), radius = inner * 1.22f),
            inner, face,
        )
    }
}

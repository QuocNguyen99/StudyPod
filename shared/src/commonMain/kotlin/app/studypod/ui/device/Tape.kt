package app.studypod.ui.device

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A turning angle that stands still when nothing plays or the user prefers less motion. */
@Composable
fun rememberReelAngle(turning: Boolean): Float {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(turning) {
        if (!turning) return@LaunchedEffect
        var last = 0L
        while (true) {
            withInfiniteAnimationFrameMillis { now ->
                if (last != 0L) angle = (angle + (now - last) * 0.09f) % 360f
                last = now
            }
        }
    }
    return angle
}

/** The tape wound on each reel. The total area stays the same, as on a real cassette. */
internal fun reelRadii(progress: Float, hub: Float, full: Float): Pair<Float, Float> {
    val done = progress.coerceIn(0f, 1f)
    fun radius(share: Float) = sqrt(hub * hub + share * (full * full - hub * hub))
    return radius(1 - done) to radius(done)
}

/** Cassette seen through the small window of the Deck model. */
@Composable
fun TapeWindow(progress: Float, turning: Boolean, shell: Color, label: Color, modifier: Modifier = Modifier) {
    val angle = rememberReelAngle(turning)
    if (LocalPixelLook.current) {
        // Few steps per turn, like the frames of a sprite.
        PixelTape(progress, (angle / 15).toInt() * 15f, shell, label, modifier)
    } else {
        Canvas(modifier) { tapeWindow(progress, angle, shell, label) }
    }
}

private fun DrawScope.tapeWindow(progress: Float, angle: Float, shell: Color, label: Color) {
    val unit = 1.dp.toPx()
    val corner = CornerRadius(12 * unit)
    drawRoundRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.5f), Color.White.copy(alpha = 0.35f))), cornerRadius = corner)
    val pad = 2.5f * unit
    val inner = Size(size.width - pad * 2, size.height - pad * 2)
    drawRoundRect(Color(0xFF15131A), Offset(pad, pad), inner, corner)

    clipRect(pad, pad, size.width - pad, size.height - pad) {
        val body = Size(size.width * 0.86f, size.height * 1.30f)
        val at = Offset(size.width * 0.07f, size.height * 0.10f)
        drawRoundRect(lerp(shell, Color.White, 0.20f), at, body, CornerRadius(9 * unit))
        drawRoundRect(label, at + Offset(9 * unit, 8 * unit), Size(body.width - 18 * unit, size.height * 0.66f), CornerRadius(5 * unit))
        repeat(2) {
            val y = at.y + 14 * unit + it * 5 * unit
            drawLine(shell.copy(alpha = 0.5f), Offset(at.x + 18 * unit, y), Offset(at.x + body.width - 18 * unit, y), 1.2f * unit)
        }
        val slot = Size(size.width * 0.46f, size.height * 0.40f)
        val slotAt = Offset((size.width - slot.width) / 2, size.height * 0.39f)
        drawRoundRect(Color(0xFF26222C), slotAt, slot, CornerRadius(slot.height / 2))
        clipRect(slotAt.x, slotAt.y, slotAt.x + slot.width, slotAt.y + slot.height) {
            reels(slotAt.y + slot.height / 2, slotAt.x + slot.height * 0.62f, slotAt.x + slot.width - slot.height * 0.62f, slot.height * 0.42f, slot.height * 1.15f, progress, angle, Color(0xFF5A3A2A), Color(0xFFF4F1EA))
        }
    }
    // Glass
    drawRoundRect(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.34f), 0.30f to Color.White.copy(alpha = 0.08f), 0.31f to Color.Transparent,
            end = Offset(size.width * 0.7f, size.height * 1.4f),
        ),
        Offset(pad, pad), inner, corner,
    )
}

/** Two reels drawn in the colours of the player's screen. A longer session has more tape: [length] is up to 1. */
@Composable
fun TapeReels(progress: Float, length: Float, turning: Boolean, ink: Color, paper: Color, modifier: Modifier = Modifier) {
    val angle = rememberReelAngle(turning)
    Canvas(modifier) {
        val unit = 1.dp.toPx()
        val line = 2 * unit
        drawRoundRect(ink, Offset(line, line), Size(size.width - line * 2, size.height - line * 2), CornerRadius(7 * unit), style = Stroke(line))
        val y = size.height * 0.46f
        val hub = size.height * 0.14f
        val full = hub * 1.25f + (size.height * 0.36f - hub * 1.25f) * length
        reels(y, size.width * 0.27f, size.width * 0.73f, hub, full, progress, angle, ink, paper)
        val foot = size.height * 0.88f
        drawLine(ink, Offset(size.width * 0.24f, foot), Offset(size.width * 0.76f, foot), line, StrokeCap.Round)
    }
}

private fun DrawScope.reels(
    y: Float, leftX: Float, rightX: Float, hub: Float, full: Float, progress: Float, angle: Float, tape: Color, hubColor: Color,
) {
    val (left, right) = reelRadii(progress, hub * 1.25f, full)
    listOf(leftX to left, rightX to right).forEach { (x, wound) ->
        val middle = Offset(x, y)
        drawCircle(tape, wound, middle)
        drawCircle(hubColor, hub, middle)
        rotate(-angle, middle) {
            repeat(6) {
                val turn = PI / 3 * it
                val way = Offset(cos(turn).toFloat(), sin(turn).toFloat())
                drawLine(tape, middle + way * (hub * 0.52f), middle + way * (hub * 0.94f), hub * 0.20f)
            }
        }
        drawCircle(tape, hub * 0.40f, middle, style = Stroke(hub * 0.16f))
    }
}

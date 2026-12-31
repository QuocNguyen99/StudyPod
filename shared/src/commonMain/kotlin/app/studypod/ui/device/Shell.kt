package app.studypod.ui.device

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.studypod.design.Finish
import app.studypod.design.PixelScene
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.design.toColor
import kotlin.math.ceil
import kotlin.random.Random

/** Only the parts of a skin that change the painted body, so moving a sticker does not repaint it. */
@Immutable
data class ShellLook(val model: PodModel, val finish: Finish, val top: Color, val bottom: Color, val scene: PixelScene) {
    constructor(skin: Skin) : this(skin.model, skin.finish, skin.body.toColor(), skin.bodyEnd.toColor(), skin.scene)
}

/** How large a body appears compared to its own size. A miniature needs only a small image. */
val LocalPaintScale = staticCompositionLocalOf { 1f }

/** Paints into an image once. The body has thousands of small marks, too many to draw every frame. */
internal fun renderOnce(size: Size, density: Density, scale: Float, draw: DrawScope.() -> Unit): ImageBitmap {
    val image = ImageBitmap((size.width * scale).toInt().coerceAtLeast(1), (size.height * scale).toInt().coerceAtLeast(1))
    val canvas = Canvas(image).apply { scale(scale, scale) }
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, size, draw)
    return image
}

@Composable
fun PodShell(look: ShellLook, modifier: Modifier = Modifier) {
    val scale = LocalPaintScale.current
    Spacer(
        modifier.drawWithCache {
            if (look.finish == Finish.Pixel) {
                val cell = pixelCell()
                val picture = pixelArt(ceil(size.width / cell).toInt(), ceil(size.height / cell).toInt()) { pixelShell(look) }
                return@drawWithCache onDrawBehind { drawPixels(picture, cell) }
            }
            val image = renderOnce(size, this, scale) { shell(look) }
            onDrawBehind { drawImage(image, dstSize = IntSize(size.width.toInt(), size.height.toInt())) }
        },
    )
}

private fun DrawScope.shell(look: ShellLook) {
    val base = Brush.linearGradient(
        listOf(look.top, lerp(look.top, look.bottom, 0.35f), look.bottom),
        start = Offset(size.width * 0.15f, 0f),
        end = Offset(size.width * 0.75f, size.height),
    )
    when (look.finish) {
        Finish.Glossy -> {
            drawRect(base)
            gloss(0.34f)
        }
        Finish.Brushed -> {
            drawRect(base)
            brushed()
        }
        Finish.Clear -> {
            drawRect(lerp(look.bottom, Color.Black, 0.45f))
            insides(look)
            drawRect(base, alpha = 0.60f)
            gloss(0.42f)
        }
        Finish.Glitter -> {
            drawRect(base)
            glitter(look.top)
            gloss(0.20f)
        }
        Finish.Matte -> {
            drawRect(base)
            grain(look.top)
        }
        Finish.Pixel -> Unit
    }
    if (look.model == PodModel.Brick) screws(look)
    bevel()
}

/** The curved reflection of a window on polished plastic. */
private fun DrawScope.gloss(strength: Float) {
    val sweep = Path().apply {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height * 0.10f)
        cubicTo(size.width * 0.62f, size.height * 0.20f, size.width * 0.30f, size.height * 0.42f, 0f, size.height * 0.74f)
        close()
    }
    drawPath(
        sweep,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = strength),
            0.55f to Color.White.copy(alpha = strength * 0.30f),
            1f to Color.White.copy(alpha = 0.02f),
            start = Offset.Zero,
            end = Offset(size.width * 0.75f, size.height * 0.62f),
        ),
    )
    drawRect(
        Brush.verticalGradient(
            0.72f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.16f),
        ),
    )
}

private fun DrawScope.brushed() {
    val random = Random(3)
    var y = 0f
    while (y < size.height) {
        val light = random.nextFloat()
        val start = random.nextFloat() * size.width * 0.5f - size.width * 0.2f
        drawLine(
            color = if (light > 0.5f) Color.White.copy(alpha = (light - 0.5f) * 0.34f) else Color.Black.copy(alpha = (0.5f - light) * 0.16f),
            start = Offset(start, y),
            end = Offset(start + size.width * (0.5f + random.nextFloat()), y),
            strokeWidth = 1f,
        )
        y += 1f + random.nextFloat() * 1.4f
    }
    // Light catches metal in broad bands across the grain.
    drawRect(
        Brush.horizontalGradient(
            0f to Color.Black.copy(alpha = 0.14f),
            0.18f to Color.White.copy(alpha = 0.30f),
            0.36f to Color.Transparent,
            0.62f to Color.White.copy(alpha = 0.22f),
            0.82f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.18f),
        ),
    )
}

private fun DrawScope.glitter(tint: Color) {
    val random = Random(5)
    val unit = 1.dp.toPx()
    val pale = lerp(tint, Color.White, 0.75f)
    val colors = listOf(Color.White, pale, Color(0xFFFFD9F0), Color(0xFFBFE6FF), Color(0xFFFFF0B8))
    repeat((size.width * size.height / (unit * unit) / 52).toInt()) {
        val at = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        val shine = random.nextFloat()
        drawCircle(
            colors.random(random).copy(alpha = 0.14f + shine * shine * 0.66f),
            radius = unit * (0.35f + random.nextFloat() * 0.75f),
            center = at,
        )
    }
    repeat(46) {
        val at = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height)
        val r = unit * (2f + random.nextFloat() * 4f)
        val glint = Path().apply {
            moveTo(at.x, at.y - r)
            quadraticTo(at.x, at.y, at.x + r, at.y)
            quadraticTo(at.x, at.y, at.x, at.y + r)
            quadraticTo(at.x, at.y, at.x - r, at.y)
            quadraticTo(at.x, at.y, at.x, at.y - r)
        }
        drawPath(glint, Color.White.copy(alpha = 0.55f + random.nextFloat() * 0.4f))
    }
}

private fun DrawScope.grain(tint: Color) {
    val random = Random(9)
    val unit = 1.dp.toPx()
    val dark = if (tint.luminance() > 0.4f) 0.07f else 0.14f
    repeat((size.width * size.height / (unit * unit) / 14).toInt()) {
        val light = random.nextBoolean()
        drawCircle(
            (if (light) Color.White else Color.Black).copy(alpha = random.nextFloat() * dark * if (light) 1.5f else 1f),
            radius = unit * 0.55f,
            center = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height),
        )
    }
    drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.10f))))
}

/** Circuit board, battery and chips seen through a clear body. */
private fun DrawScope.insides(look: ShellLook) {
    val random = Random(17)
    val unit = 1.dp.toPx()
    val copper = lerp(look.top, Color.White, 0.55f)
    val board = Rect(size.width * 0.07f, size.height * 0.05f, size.width * 0.93f, size.height * 0.97f)
    drawRoundRect(
        lerp(look.bottom, Color.Black, 0.25f), board.topLeft, board.size, CornerRadius(18 * unit),
    )
    drawRoundRect(copper.copy(alpha = 0.5f), board.topLeft, board.size, CornerRadius(18 * unit), style = Stroke(1.4f * unit))

    // Traces run straight, turn once at 45 degrees and end in a pad, as on a real board.
    repeat(34) {
        val from = Offset(
            board.left + random.nextFloat() * board.width,
            board.top + random.nextFloat() * board.height,
        )
        val run = (30 + random.nextInt(90)) * unit
        val turn = (10 + random.nextInt(26)) * unit * if (random.nextBoolean()) 1 else -1
        val vertical = random.nextBoolean()
        val corner = if (vertical) from + Offset(0f, run) else from + Offset(run, 0f)
        val bend = corner + Offset(turn, kotlin.math.abs(turn))
        val trace = Path().apply {
            moveTo(from.x, from.y)
            lineTo(corner.x, corner.y)
            lineTo(bend.x, bend.y)
        }
        clipPath(Path().apply { addRoundRect(RoundRect(board, CornerRadius(18 * unit))) }) {
            drawPath(trace, copper.copy(alpha = 0.55f), style = Stroke(1.5f * unit, cap = StrokeCap.Round))
            drawCircle(copper.copy(alpha = 0.8f), 2.8f * unit, from)
            drawCircle(copper.copy(alpha = 0.8f), 2.8f * unit, bend)
        }
    }

    fun chip(x: Float, y: Float, w: Float, h: Float) {
        val at = Offset(size.width * x, size.height * y)
        val area = Size(w * unit, h * unit)
        var pin = 4 * unit
        while (pin < area.width - 4 * unit) {
            drawLine(copper, at + Offset(pin, -4 * unit), at + Offset(pin, area.height + 4 * unit), 1.6f * unit)
            pin += 6 * unit
        }
        drawRoundRect(Color(0xFF14161C), at, area, CornerRadius(2 * unit))
        drawCircle(Color.White.copy(alpha = 0.4f), 1.6f * unit, at + Offset(6 * unit, 6 * unit))
    }
    chip(0.12f, 0.47f, 54f, 30f)
    chip(0.70f, 0.90f, 66f, 26f)
    chip(0.13f, 0.90f, 40f, 34f)

    val battery = Rect(size.width * 0.66f, size.height * 0.455f, size.width * 0.90f, size.height * 0.515f)
    drawRoundRect(Color(0xFFE9EDF2), battery.topLeft, battery.size, CornerRadius(5 * unit))
    drawRoundRect(
        Color(0xFFFF7A3D), battery.topLeft, Size(battery.width * 0.24f, battery.height), CornerRadius(5 * unit),
    )
}

private fun DrawScope.screws(look: ShellLook) {
    val unit = 1.dp.toPx()
    val inset = 17 * unit
    val metal = lerp(look.bottom, Color.White, 0.35f)
    listOf(
        Offset(inset, size.height - inset) to 0.6f,
        Offset(size.width - inset, size.height - inset) to 2.0f,
    ).forEach { (at, turn) ->
        drawCircle(Color.Black.copy(alpha = 0.28f), 7.5f * unit, at)
        drawCircle(Brush.linearGradient(listOf(Color.White, metal), at - Offset(5 * unit, 5 * unit), at + Offset(5 * unit, 5 * unit)), 6 * unit, at)
        val arm = Offset(kotlin.math.cos(turn), kotlin.math.sin(turn)) * (4.2f * unit)
        drawLine(Color(0xFF4A4A4A), at - arm, at + arm, 1.8f * unit, StrokeCap.Round)
        val cross = Offset(-arm.y, arm.x)
        drawLine(Color(0xFF4A4A4A), at - cross, at + cross, 1.8f * unit, StrokeCap.Round)
    }
}

/** Light on the upper edge and shade on the lower one give the slab its thickness. */
private fun DrawScope.bevel() {
    val edge = 5.dp.toPx()
    drawRect(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent), endX = edge), size = Size(edge, size.height))
    drawRect(
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.26f)), startX = size.width - edge, endX = size.width),
        topLeft = Offset(size.width - edge, 0f),
        size = Size(edge, size.height),
    )
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.26f)), startY = size.height - edge * 1.6f, endY = size.height),
        topLeft = Offset(0f, size.height - edge * 1.6f),
        size = Size(size.width, edge * 1.6f),
    )
}

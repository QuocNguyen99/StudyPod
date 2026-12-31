package app.studypod.ui.device

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.design.Finish
import app.studypod.design.LocalType
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.design.drawSticker
import app.studypod.design.stickerArt
import app.studypod.design.toColor
import app.studypod.ui.Icon
import app.studypod.ui.PodIcon
import app.studypod.ui.Text
import kotlin.math.roundToInt
import okio.Path

/** What the wheel and the keys of a player do. A miniature on the desk has none. */
class PodControls(
    /** A finger landed on the wheel or the middle button. */
    val onTouch: () -> Unit = {},
    val onTurn: (Int) -> Unit = {},
    /** A swipe that began on the middle button, in rows. Positive is down. */
    val onSwipe: (Int) -> Unit = {},
    /** The middle button went down. [onKey] follows when it comes up again, unless it was held. */
    val onCenterDown: () -> Unit = {},
    val onKey: (PodKey) -> Unit = {},
    val onHoldCenter: () -> Unit = {},
    /** True while a list is shown that is long enough for a fast turn to speed up. */
    val longList: () -> Boolean = { false },
)

@Composable
private fun placed(rect: Rect): Modifier = with(LocalDensity.current) {
    Modifier.offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }.size(rect.width.toDp(), rect.height.toDp())
}

/** The complete player: body, border, screen, keys, wheel, stickers and charm. */
@Composable
fun PodBody(
    skin: Skin,
    photoPath: (String) -> Path,
    modifier: Modifier = Modifier,
    topInset: Dp = 47.dp,
    bottomInset: Dp = 30.dp,
    controls: PodControls? = null,
    selectedSticker: String? = null,
    tapeProgress: Float = 0.35f,
    dial: Float? = null,
    playing: Boolean = false,
    still: Boolean = true,
    keys: @Composable RowScope.(ink: Color) -> Unit = {},
    lcd: @Composable (Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val pixel = skin.finish == Finish.Pixel
    var swings by remember { mutableIntStateOf(0) }
    val swinging = remember(controls) {
        controls?.let {
            PodControls(
                it.onTouch, { notches -> swings += notches; it.onTurn(notches) }, { rows -> swings += rows; it.onSwipe(rows) },
                it.onCenterDown, it.onKey, it.onHoldCenter, it.longList,
            )
        }
    }
    CompositionLocalProvider(LocalPixelLook provides pixel) {
        BoxWithConstraints(modifier) {
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val layout = remember(skin.model, pixel, skin.engraving.isBlank(), width, height, topInset, bottomInset, density) {
                with(density) {
                    val foot = bottomInset.toPx() + if (skin.engraving.isBlank()) 0f else 20.dp.toPx()
                    PodLayout.of(skin.model, width.toFloat(), height.toFloat(), topInset.toPx(), foot, density).let { if (pixel) it.onGrid(pixelCell()) else it }
                }
            }
            val look = remember(skin.model, skin.finish, skin.body, skin.bodyEnd, skin.scene) { ShellLook(skin) }
            PodShell(look, Modifier.fillMaxSize())
            PodTrim(skin.trim, skin.trimColor.toColor(), layout, Modifier.fillMaxSize())

            Screen(layout, skin, lcd)

            if (layout.window != null) {
                TapeWindow(tapeProgress, playing && !still, skin.button.toColor(), Color(0xFFFFF6E3), placed(layout.window))
            }
            val ink = printOn(lerp(skin.body.toColor(), skin.bodyEnd.toColor(), 0.5f))
            Row(placed(layout.keys), Arrangement.SpaceBetween, Alignment.CenterVertically) { keys(ink) }
            if (layout.transport != null) {
                Row(placed(layout.transport), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                    transportKeys.forEach { (key, icon) -> TransportKey(skin, key, icon, controls?.let { { it.onKey(key) } }) }
                }
            }

            val radius = layout.wheelRadius
            val wheel = Rect(layout.wheelCenter - Offset(radius, radius), Size(radius * 2, radius * 2))
            PodWheel(
                skin,
                swinging,
                modifier = placed(wheel),
                dial = dial,
            )

            if (skin.engraving.isNotBlank()) {
                Engraving(
                    skin.engraving, skin.bodyEnd.toColor(),
                    Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset, start = 56.dp, end = 56.dp),
                )
            }
            StickerLayer(skin.stickers, IntSize(width, height), photoPath, selectedSticker)
            if (skin.charm != null) {
                val hook = Offset(width - 27 * density.density, wheel.top - 6 * density.density)
                Charm(skin.charm, skin.trimColor.toColor(), swings, still, Modifier.offset { IntOffset(hook.x.roundToInt(), hook.y.roundToInt()) })
            }
        }
    }
}

@Composable
private fun Screen(layout: PodLayout, skin: Skin, lcd: @Composable (Modifier) -> Unit) {
    val corner = with(LocalDensity.current) { layout.screenCorner.toDp() }
    if (skin.finish == Finish.Pixel) {
        val cell = with(LocalDensity.current) { pixelCell().toDp() }
        Box(
            placed(layout.screen).drawBehind {
                // On a dark body a dark frame alone would not show.
                val rim = if (skin.body.toColor().luminance() < 0.12f) lerp(skin.body.toColor(), Color.White, 0.45f) else Color(0xFF17132A)
                val side = cell.toPx()
                val steps = (layout.screenCorner / side).roundToInt()
                translate(0f, side) { drawPath(pixelRound(size, side, steps), Color.White.copy(alpha = 0.30f)) }
                drawPath(pixelRound(size, side, steps), rim)
                inset(side) { drawPath(pixelRound(size, side, steps - 1), Color(0xFF17132A)) }
            }.padding(cell * 2),
        ) { lcd(Modifier.fillMaxSize().clip(PixelShape(corner - cell))) }
        return
    }
    val frame = if (skin.model == PodModel.Brick) 8.dp else 5.dp
    Box(
        placed(layout.screen).drawBehind {
            val out = 1.6.dp.toPx()
            drawRoundRect(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.40f), Color.White.copy(alpha = 0.50f))),
                Offset(-out, -out), Size(size.width + out * 2, size.height + out * 2), CornerRadius(layout.screenCorner + out),
            )
            drawRoundRect(Color(0xFF121116), cornerRadius = CornerRadius(layout.screenCorner))
        }.padding(frame),
    ) {
        val shape = RoundedCornerShape((corner - frame * 0.6f).coerceAtLeast(2.dp))
        lcd(Modifier.fillMaxSize().clip(shape))
        // A pane of glass over the lit area.
        Canvas(Modifier.fillMaxSize().clip(shape)) {
            drawRect(
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.17f), 0.34f to Color.White.copy(alpha = 0.05f), 0.345f to Color.Transparent,
                    end = Offset(size.width * 0.8f, size.height * 1.1f),
                ),
            )
        }
    }
}

@Composable
private fun TransportKey(skin: Skin, key: PodKey, icon: PodIcon?, onClick: (() -> Unit)?) {
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val face = skin.wheel.toColor()
    val ink = lerp(printOn(face), skin.button.toColor(), if (skin.button.toColor().luminance() < 0.5f) 0.75f else 0f)
    val label = when (key) {
        PodKey.Previous -> Strings.PREVIOUS_SONG
        PodKey.Next -> Strings.NEXT_SONG
        PodKey.PlayPause -> Strings.PLAY_PAUSE
        else -> Strings.WHEEL_MENU
    }
    Box(
        Modifier.size(52.dp).drawBehind {
            if (skin.finish == Finish.Pixel) {
                pixelKey(face, printOn(face), pixelPrint.getValue(key).takeIf { icon != null }, pressed)
                return@drawBehind
            }
            drawCircle(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.White.copy(alpha = 0.45f))))
            val r = size.minDimension / 2 - 2.4.dp.toPx()
            val top = lerp(face, Color.White, if (pressed) 0f else 0.35f)
            val low = lerp(face, Color.Black, if (pressed) 0.04f else 0.14f)
            drawCircle(Brush.verticalGradient(if (pressed) listOf(low, top) else listOf(top, low)), r)
        }.clip(CircleShape).then(
            // On a miniature the keys are only painted, and a tap belongs to whatever holds the miniature.
            if (onClick == null) Modifier
            else Modifier.clickable(touches, indication = null, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        ),
        Alignment.Center,
    ) {
        if (icon != null) {
            if (skin.finish != Finish.Pixel) Icon(icon, ink, 19.dp)
        } else Text(Strings.MENU, LocalType.current.pixelSmall, if (skin.finish == Finish.Pixel) printOn(face) else ink)
    }
}

/** A round key made of squares. While [pressed] it loses its highlight and moves into its shadow. */
private fun DrawScope.pixelKey(face: Color, ink: Color, print: List<String>?, pressed: Boolean) {
    val cell = pixelCell()
    val r = (size.minDimension / 2 / cell).toInt()
    val image = pixelArt(r * 2, r * 2) {
        disc(r, r, r, lerp(face, Color(0xFF14101F), 0.78f))
        disc(r, r, r - 1, lerp(face, Color.Black, if (pressed) 0.12f else 0.22f))
        if (!pressed) disc(r, r - 1, r - 2, face)
    }
    drawPixels(image, cell)
    if (print != null) printPixels(print, r - print[0].length / 2, r - print.size / 2 + if (pressed) 0 else -1, cell, ink)
}

/** A small key set into the body, for the actions that need the touch screens. */
@Composable
fun BodyKey(text: String, icon: PodIcon, ink: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val touches = remember { MutableInteractionSource() }
    val pressed by touches.collectIsPressedAsState()
    val light = ink.luminance() < 0.5f
    val pixel = LocalPixelLook.current
    Row(
        modifier.height(44.dp).clickable(touches, indication = null, role = Role.Button, onClick = onClick).padding(vertical = 4.dp)
            .drawBehind {
                if (pixel) {
                    val cell = pixelCell().toFloat()
                    val plate = if (light) Color(0xFFFFFDF5) else Color(0xFF2A2740)
                    drawPath(pixelRound(size, cell, 2), if (light) Color(0xFF2B2440) else Color(0xFFE9E6FA))
                    inset(cell / 2) { drawPath(pixelRound(size, cell, 2), if (pressed) lerp(plate, Color.Gray, 0.35f) else plate) }
                    return@drawBehind
                }
                val corner = CornerRadius(size.height / 2)
                val face = if (light) Color.White else Color.Black
                drawRoundRect(Color.Black.copy(alpha = 0.22f), Offset(0f, 1.2.dp.toPx()), size, corner)
                drawRoundRect(lerp(face, if (light) Color(0xFFDADADA) else Color(0xFF3A3A40), if (pressed) 0.8f else 0.25f).copy(alpha = 0.90f), cornerRadius = corner)
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (light) 0.9f else 0.25f), Color.Transparent), endY = size.height * 0.5f), cornerRadius = corner)
            }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val print = if (light) Color(0xFF22252A) else Color(0xFFF3F2F6)
        Icon(icon, print, 15.dp)
        Spacer(Modifier.width(7.dp))
        Text(text, if (pixel) LocalType.current.pixelSmall else LocalType.current.label, print, maxLines = 1)
    }
}

/** Letters pressed into the plastic: a dark edge above and a light one below. */
@Composable
private fun Engraving(text: String, body: Color, modifier: Modifier) {
    val style = LocalType.current.pixel
    Box(modifier.fillMaxWidth(), Alignment.Center) {
        Text(text, style, Color.White.copy(alpha = 0.55f), Modifier.offset(y = 1.dp), TextAlign.Center, 1)
        Text(text, style, lerp(body, Color.Black, if (body.luminance() > 0.2f) 0.55f else 0.8f), Modifier, TextAlign.Center, 1)
    }
}

/** A bead strap on the edge of the body. It swings a little whenever the wheel turns. */
@Composable
private fun Charm(art: String, bead: Color, swings: Int, still: Boolean, modifier: Modifier) {
    val angle = remember { Animatable(0f) }
    LaunchedEffect(swings) {
        if (swings != 0 && !still) {
            angle.animateTo(0f, spring(dampingRatio = 0.16f, stiffness = 60f), initialVelocity = if (swings % 2 == 0) 130f else -130f)
        }
    }
    val picture = remember(art) { stickerArt(art) }
    val pixel = LocalPixelLook.current
    Canvas(
        modifier.size(1.dp).graphicsLayer {
            rotationZ = angle.value.coerceIn(-24f, 24f)
            transformOrigin = TransformOrigin(0f, 0f)
        },
    ) {
        val unit = 1.dp.toPx()
        drawCircle(Color.Black.copy(alpha = 0.55f), 4.4f * unit, Offset.Zero)
        drawCircle(Color.White.copy(alpha = 0.5f), 4.4f * unit, Offset(0f, 0.8f * unit), alpha = 0.4f)
        repeat(4) {
            val at = Offset(0f, (6 + it * 7.4f) * unit)
            val r = 3.9f * unit
            val tone = if (it % 2 == 0) bead else lerp(bead, Color(0xFFFF6FA3), 0.55f)
            if (pixel) {
                drawRect(Color(0xFF17132A), at - Offset(r, r), Size(r, r) * 2f)
                drawRect(tone, at - Offset(r, r) + Offset(unit, unit) * 1.4f, Size(r - 1.4f * unit, r - 1.4f * unit) * 2f)
                return@repeat
            }
            drawCircle(Color.Black.copy(alpha = 0.25f), r, at + Offset(0.8f, 1.6f) * unit)
            drawCircle(Brush.radialGradient(listOf(Color.White, tone, lerp(tone, Color.Black, 0.35f)), at - Offset(r, r) * 0.35f, r * 1.7f), r, at)
        }
        val side = 45 * unit
        translate(-side / 2, 31 * unit) {
            scale(side / size.width, side / size.height, Offset.Zero) { drawSticker(picture) }
        }
    }
}

val MiniWidth = 390.dp
val MiniHeight = 800.dp

/** A complete player drawn at its natural size and shrunk to [height], with rounded corners and a shadow. */
@Composable
fun PodMiniature(
    height: Dp,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val factor = height / MiniHeight
    Box(modifier.size(MiniWidth * factor, height), Alignment.Center) {
        CompositionLocalProvider(LocalPaintScale provides factor) {
            content(
                Modifier.requiredSize(MiniWidth, MiniHeight)
                    .graphicsLayer { scaleX = factor; scaleY = factor }
                    .shadow(26.dp, RoundedCornerShape(54.dp))
                    .clip(RoundedCornerShape(54.dp))
                    .background(Color.Black),
            )
        }
    }
}

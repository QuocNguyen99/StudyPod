package app.studypod.ui.device

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import app.studypod.Strings
import app.studypod.design.LocalType
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.design.toColor
import app.studypod.ui.PodIcon
import app.studypod.ui.drawIcon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class PodKey { Menu, Next, Previous, PlayPause, Center }

/** Turns finger angles into notches. Kept apart from the drawing so it can be tested. */
class WheelTracker(private val notch: Float = 20f) {
    private var last = 0f
    private var rest = 0f
    private var lastNotchAt = 0L

    /** True once the finger has turned far enough that the touch is no longer a button press. */
    var turning = false
        private set

    fun start(angle: Float) {
        last = angle
        rest = 0f
        lastNotchAt = 0
        turning = false
    }

    /** Returns the notches passed since the last call. Positive is clockwise. */
    fun move(angle: Float, timeMs: Long): Int {
        var delta = angle - last
        // Crossing the 180 degree line must not count as a full turn back.
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        last = angle
        rest += delta
        if (!turning && abs(rest) > START_SLOP) turning = true
        if (!turning) return 0
        val notches = (rest / notch).toInt()
        if (notches == 0) return 0
        rest -= notches * notch
        // A fast spin skips ahead, otherwise hundreds of songs would take dozens of turns.
        val quick = lastNotchAt != 0L && timeMs - lastNotchAt < 38
        lastNotchAt = timeMs
        return if (quick) notches * 3 else notches
    }

    private companion object {
        const val START_SLOP = 9f
    }
}

@Composable
fun PodWheel(
    skin: Skin,
    onTurn: (Int) -> Unit,
    onKey: (PodKey) -> Unit,
    onHoldCenter: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val turn by rememberUpdatedState(onTurn)
    val key by rememberUpdatedState(onKey)
    val hold by rememberUpdatedState(onHoldCenter)
    var pressed by remember { mutableStateOf<PodKey?>(null) }
    var finger by remember { mutableStateOf<Offset?>(null) }
    var spin by remember { mutableFloatStateOf(0f) }
    val press by animateFloatAsState(if (pressed == PodKey.Center) 1f else 0f, tween(90))
    val glow by animateFloatAsState(if (finger != null) 1f else 0f, tween(180))
    var lastFinger by remember { mutableStateOf(Offset.Zero) }
    val measurer = rememberTextMeasurer()
    val label = LocalType.current.label.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.06.em)
    val model = skin.model
    val centerShare = centerShare(model)

    val controls = if (!enabled) {
        Modifier
    } else {
        Modifier
            .semantics {
                contentDescription = Strings.WHEEL
                onClick(Strings.WHEEL_SELECT) { key(PodKey.Center); true }
                customActions = listOf(
                    CustomAccessibilityAction(Strings.WHEEL_NEXT_ITEM) { turn(1); true },
                    CustomAccessibilityAction(Strings.WHEEL_PREVIOUS_ITEM) { turn(-1); true },
                    CustomAccessibilityAction(Strings.WHEEL_MENU) { key(PodKey.Menu); true },
                    CustomAccessibilityAction(Strings.PLAY_PAUSE) { key(PodKey.PlayPause); true },
                    CustomAccessibilityAction(Strings.NEXT_SONG) { key(PodKey.Next); true },
                    CustomAccessibilityAction(Strings.PREVIOUS_SONG) { key(PodKey.Previous); true },
                )
            }
            .pointerInput(model) {
                wheelGestures(
                    centerShare = centerShare,
                    labelled = model != PodModel.Brick,
                    onPress = { which, at ->
                        pressed = which
                        finger = at
                        if (at != null) lastFinger = at
                    },
                    onSpin = { spin += it },
                    onTurn = { turn(it) },
                    onKey = { key(it) },
                    onHold = { hold() },
                )
            }
    }
    Canvas(modifier.then(controls)) {
        ring(skin, spin)
        if (glow > 0f && pressed != PodKey.Center) touchGlow(lastFinger, glow, skin, centerShare)
        if (model != PodModel.Brick) labels(skin, measurer, label, pressed)
        centerButton(skin, press, centerShare)
    }
}

private fun centerShare(model: PodModel) = if (model == PodModel.Pebble) 0.40f else 0.36f

private suspend fun PointerInputScope.wheelGestures(
    centerShare: Float,
    labelled: Boolean,
    onPress: (PodKey?, Offset?) -> Unit,
    onSpin: (Float) -> Unit,
    onTurn: (Int) -> Unit,
    onKey: (PodKey) -> Unit,
    onHold: () -> Unit,
) = awaitEachGesture {
    val radius = size.width / 2f
    val middle = Offset(size.width / 2f, size.height / 2f)
    fun angleOf(at: Offset) = atan2(at.y - middle.y, at.x - middle.x) * 180f / PI.toFloat()

    val down = awaitFirstDown()
    val distance = (down.position - middle).getDistance()
    if (distance > radius * 1.04f) return@awaitEachGesture
    down.consume()

    if (distance < radius * centerShare) {
        onPress(PodKey.Center, down.position)
        val released = withTimeoutOrNull(HOLD_MS) { awaitRelease() }
        onPress(null, null)
        if (released == null) {
            onHold()
            awaitRelease()
        } else if (released) {
            onKey(PodKey.Center)
        }
        return@awaitEachGesture
    }

    val start = angleOf(down.position)
    val zone = when {
        !labelled -> null
        start in -135f..-45f -> PodKey.Menu
        start in -45f..45f -> PodKey.Next
        start in 45f..135f -> PodKey.PlayPause
        else -> PodKey.Previous
    }
    onPress(zone, down.position)
    val tracker = WheelTracker().apply { start(start) }
    var previous = start
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == down.id } ?: break
        if (change.changedToUp()) {
            change.consume()
            if (!tracker.turning && zone != null) onKey(zone)
            break
        }
        if (!change.pressed) break
        // Close to the middle a tiny move is a huge angle, so the finger has to stay on the ring.
        if ((change.position - middle).getDistance() > radius * 0.18f) {
            val angle = angleOf(change.position)
            val notches = tracker.move(angle, change.uptimeMillis)
            if (tracker.turning) {
                onPress(null, change.position)
                var delta = angle - previous
                if (delta > 180f) delta -= 360f
                if (delta < -180f) delta += 360f
                onSpin(delta)
            }
            previous = angle
            if (notches != 0) onTurn(notches)
        }
        change.consume()
    }
    onPress(null, null)
}

private const val HOLD_MS = 550L

/** True when the finger was lifted, false when something else already used the touch. */
private suspend fun AwaitPointerEventScope.awaitRelease(): Boolean {
    while (true) {
        val event = awaitPointerEvent()
        val taken = event.changes.any { it.isConsumed }
        event.changes.forEach { it.consume() }
        if (event.changes.none { it.pressed }) return !taken
    }
}

private fun DrawScope.ring(skin: Skin, spin: Float) {
    val r = size.minDimension / 2
    val face = skin.wheel.toColor()
    val rim = skin.wheelEnd.toColor()
    val unit = 1.dp.toPx()

    // The groove the wheel sits in: dark above, light below.
    drawCircle(
        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.34f), Color.White.copy(alpha = 0.40f))),
        r, center,
    )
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

private fun DrawScope.touchGlow(at: Offset, strength: Float, skin: Skin, centerShare: Float) {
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

private fun DrawScope.labels(skin: Skin, measurer: TextMeasurer, style: TextStyle, pressed: PodKey?) {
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

private fun DrawScope.centerButton(skin: Skin, press: Float, share: Float) {
    val unit = 1.dp.toPx()
    val r = size.minDimension / 2 * share
    val color = skin.button.toColor()
    drawCircle(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.32f), Color.White.copy(alpha = 0.45f)), center.y - r, center.y + r), r, center)
    val inner = r - 1.8f * unit
    val hollow = skin.model == PodModel.Classic || skin.model == PodModel.Brick
    val light = lerp(color, Color.White, 0.30f)
    val dark = lerp(color, Color.Black, 0.14f)
    val shift = press * 0.35f
    drawCircle(
        Brush.verticalGradient(
            if (hollow) listOf(lerp(dark, color, shift), lerp(light, color, shift)) else listOf(lerp(light, dark, shift), lerp(dark, color, shift)),
            center.y - inner, center.y + inner,
        ),
        inner, center,
    )
    if (press > 0f) drawCircle(Color.Black.copy(alpha = 0.12f * press), inner, center)
    if (!hollow) {
        drawOval(
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f * (1 - press)), Color.Transparent), center.y - inner * 0.88f, center.y - inner * 0.1f),
            topLeft = Offset(center.x - inner * 0.62f, center.y - inner * 0.88f),
            size = Size(inner * 1.24f, inner * 0.80f),
        )
    }
}

/** The four round keys above the wheel of [PodModel.Brick]. */
internal val transportKeys = listOf(
    PodKey.Previous to PodIcon.Previous,
    PodKey.Menu to null,
    PodKey.PlayPause to PodIcon.PlayPause,
    PodKey.Next to PodIcon.Next,
)

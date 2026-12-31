package app.studypod.ui.device

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

internal suspend fun PointerInputScope.wheelGestures(
    centerShare: Float,
    /** False when the ring has no keys printed on it. */
    labelled: Boolean,
    motion: WheelMotion,
    controls: () -> PodControls?,
) = awaitEachGesture {
    val radius = size.width / 2f
    val middle = Offset(size.width / 2f, size.height / 2f)

    val down = awaitFirstDown()
    val distance = (down.position - middle).getDistance()
    if (distance > radius * 1.04f) return@awaitEachGesture
    down.consume()
    controls()?.onTouch?.invoke()

    if (distance >= radius * centerShare) {
        turnRing(down, middle, radius, labelled, motion, controls)
        return@awaitEachGesture
    }
    motion.centerDown()
    controls()?.onCenterDown?.invoke()
    val end = withTimeoutOrNull(HOLD_MS) { awaitCenter(down) } ?: CenterEnd.Held
    if (end == CenterEnd.Held) controls()?.onHoldCenter?.invoke()
    if (end == CenterEnd.Tapped) controls()?.onKey?.invoke(PodKey.Center)
    if (end == CenterEnd.Held) awaitRelease()
    motion.centerUp()
    if (end == CenterEnd.Slid) {
        val entry = swipeFromCenter(down, middle, radius * centerShare, controls)
        if (entry != null) turnRing(entry.change, middle, radius, false, motion, controls, entry)
    }
    motion.lift()
}

/** Follows a finger on the ring until it is lifted. With an [entry] it came from the middle button and already turns. */
private suspend fun AwaitPointerEventScope.turnRing(
    down: PointerInputChange, middle: Offset, radius: Float, labelled: Boolean,
    motion: WheelMotion, controls: () -> PodControls?, entry: RingEntry? = null,
) {
    val start = entry?.angle ?: angleOf(down.position, middle)
    val zone = when {
        !labelled -> null
        start in -135f..-45f -> PodKey.Menu
        start in -45f..45f -> PodKey.Next
        start in 45f..135f -> PodKey.PlayPause
        else -> PodKey.Previous
    }
    val tracker = WheelTracker { controls()?.longList?.invoke() == true }
    tracker.start(start, entry?.timeMs ?: down.uptimeMillis)
    motion.touch(zone, down.position)
    var previous = start
    var onRing = true
    var clicked = false
    // The original needed a real push for its keys. Here only a quick tap is one, so a resting finger does nothing.
    var mayPress = zone != null
    var held = 0L
    fun turnTo(at: Offset, timeMs: Long) {
        // Close to the middle a tiny move is a huge angle, so the finger has to stay on the ring.
        if ((at - middle).getDistance() <= radius * INNER_SHARE) {
            onRing = false
            return
        }
        val angle = angleOf(at, middle)
        if (onRing) {
            val notches = tracker.move(angle, timeMs)
            if (tracker.turning) {
                motion.touch(null, at)
                motion.turn(shortestTurn(previous, angle))
            }
            if (notches != 0) controls()?.onTurn?.invoke(notches)
        } else {
            tracker.resume(angle, timeMs)
        }
        previous = angle
        onRing = true
    }
    if (entry != null) turnTo(down.position, down.uptimeMillis)
    while (true) {
        val event = if (mayPress && !tracker.turning) {
            withTimeoutOrNull((TAP_MS - held).coerceAtLeast(1)) { awaitPointerEvent() }
        } else {
            awaitPointerEvent()
        }
        if (event == null) {
            mayPress = false
            motion.touch(null, down.position)
            continue
        }
        val change = event.changes.firstOrNull { it.id == down.id } ?: break
        held = change.uptimeMillis - down.uptimeMillis
        // Asked before consuming: a consumed change no longer counts as a finger that was lifted.
        val lifted = change.changedToUp()
        change.consume()
        if (lifted) {
            clicked = mayPress && !tracker.turning && held <= TAP_MS
            break
        }
        if (!change.pressed) break
        turnTo(change.position, change.uptimeMillis)
    }
    motion.lift()
    if (clicked && zone != null) controls()?.onKey?.invoke(zone)
}

/** A finger that came from the middle button and now goes around: where and when it left the button. */
private class RingEntry(val change: PointerInputChange, val angle: Float, val timeMs: Long)

/**
 * A finger that slides off a press moves the selection up or down, one row for every [ROW]. The original had no
 * sensor in the button, but on glass nothing tells the thumb where the button ends. The swipe goes on past the edge,
 * until the finger clearly goes around rather than away. Then this returns, and the ring takes over.
 */
private suspend fun AwaitPointerEventScope.swipeFromCenter(
    down: PointerInputChange, middle: Offset, buttonRadius: Float, controls: () -> PodControls?,
): RingEntry? {
    var at = down.position
    var travel = 0f
    var left: PointerInputChange? = null
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return null
        change.consume()
        val step = change.position - at
        at = change.position
        val out = at - middle
        val distance = out.getDistance()
        if (distance <= buttonRadius) {
            left = null
            travel += step.y
        } else {
            // On the ring only the way outwards or inwards belongs to the swipe. The way around belongs to the ring.
            val away = out / distance
            travel += (step.x * away.x + step.y * away.y) * away.y
            val edge = left ?: change.also { left = it }
            val angle = angleOf(edge.position, middle)
            val around = abs(shortestTurn(angle, angleOf(at, middle))) * PI.toFloat() / 180 * distance
            val outwards = abs(distance - (edge.position - middle).getDistance())
            if (change.pressed && around > maxOf(outwards, SLIDE.toPx())) return RingEntry(change, angle, edge.uptimeMillis)
        }
        val row = ROW.toPx()
        val rows = (travel / row).toInt()
        if (rows != 0) {
            travel -= rows * row
            controls()?.onSwipe?.invoke(rows)
        }
        if (!change.pressed) return null
    }
}

private enum class CenterEnd { Tapped, Held, Slid, Lost }

/** Follows the finger on the middle button until it is lifted or slides. */
private suspend fun AwaitPointerEventScope.awaitCenter(down: PointerInputChange): CenterEnd {
    while (true) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: return CenterEnd.Lost
        if (change.isConsumed) return CenterEnd.Lost
        change.consume()
        if (!change.pressed) return CenterEnd.Tapped
        if ((change.position - down.position).getDistance() > SLIDE.toPx()) return CenterEnd.Slid
    }
}

private suspend fun AwaitPointerEventScope.awaitRelease() {
    do {
        val event = awaitPointerEvent()
        event.changes.forEach { it.consume() }
    } while (event.changes.any { it.pressed })
}

private fun angleOf(at: Offset, middle: Offset) = atan2(at.y - middle.y, at.x - middle.x) * 180f / PI.toFloat()

/** A thumb rolls a little while it presses, so this is more than the usual distance for a drag. */
private val SLIDE = 14.dp
private val ROW = 16.dp
private const val INNER_SHARE = 0.18f
private const val TAP_MS = 300L
private const val HOLD_MS = 550L

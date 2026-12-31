package app.studypod.ui.device

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

/**
 * Turns finger angles into notches, the way the original click wheel felt: a notch is always the same distance
 * when turning slowly, and rows run by evenly, never in jumps, when turning fast.
 *
 * [mayAccelerate] is only asked during a fast turn. It says whether speeding up makes sense for what is on screen.
 */
class WheelTracker(private val notch: Float = 15f, private val mayAccelerate: () -> Boolean = { false }) {
    private var last = 0f
    private var lastAt = 0L

    /** Degrees since the last notch. */
    private var rest = 0f

    /** Degrees turned against [direction] that may still be a trembling finger. */
    private var back = 0f
    private var direction = 0f

    /** Degrees per second, smoothed, negative when turning counterclockwise. */
    private var speed = 0f

    /** Degrees that arrived without any time passing. They count for the speed of the next move. */
    private var untimed = 0f

    /** True once the finger has turned far enough that the touch is no longer a button press. */
    var turning = false
        private set

    fun start(angle: Float, timeMs: Long) {
        resume(angle, timeMs)
        rest = 0f
        turning = false
    }

    /** The finger is back on the ring after crossing the middle. The way across does not count as turning. */
    fun resume(angle: Float, timeMs: Long) {
        last = angle
        lastAt = timeMs
        back = 0f
        speed = 0f
        untimed = 0f
    }

    /** Returns the notches passed since the last call. Positive is clockwise. */
    fun move(angle: Float, timeMs: Long): Int {
        val delta = shortestTurn(last, angle)
        last = angle
        measure(delta, timeMs)
        when {
            !turning -> {
                rest += delta
                if (abs(rest) <= START_SLOP) return 0
                turning = true
                direction = sign(rest)
            }
            back != 0f || delta * direction < 0 -> {
                back += delta
                if (back * direction >= 0) {
                    rest += back
                    back = 0f
                } else if (abs(back) > REVERSE_SLOP) {
                    // The next notch is a full notch away from where the finger turned around, whatever was left over before.
                    direction = -direction
                    rest = back
                    back = 0f
                }
            }
            else -> rest += delta * acceleration()
        }
        val notches = (rest / notch).toInt()
        rest -= notches * notch
        return notches
    }

    private fun measure(delta: Float, timeMs: Long) {
        untimed += delta
        val elapsed = timeMs - lastAt
        if (elapsed <= 0) return
        speed += (untimed / elapsed * 1_000 - speed) * (1 - exp(-elapsed / SMOOTHING_MS))
        untimed = 0f
        lastAt = timeMs
    }

    private fun acceleration(): Float {
        val ratio = abs(speed) / FAST
        return if (ratio > 1f && mayAccelerate()) (ratio * ratio).coerceAtMost(MAX_ACCELERATION) else 1f
    }

    private companion object {
        const val START_SLOP = 9f
        const val REVERSE_SLOP = 2.5f

        /** Degrees per second. Three quarters of a turn in a second is still reading speed. */
        const val FAST = 270f
        const val MAX_ACCELERATION = 8f
        const val SMOOTHING_MS = 50f
    }
}

/** Degrees from one angle to another. Crossing the 180 degree line does not count as a full turn back. */
internal fun shortestTurn(from: Float, to: Float): Float {
    val delta = to - from
    return if (delta > 180f) delta - 360f else if (delta < -180f) delta + 360f else delta
}

/** Decides which notches are heard and felt. Motors and ears blur anything faster into a buzz. */
class TickPacer {
    private var lastAt: Long? = null

    /** Returns how strong the tick should be, up to 1, or null when it comes too soon after the one before. */
    fun strength(timeMs: Long): Float? {
        val gap = lastAt?.let { timeMs - it } ?: SLOW_MS
        if (gap < SHORTEST_MS) return null
        lastAt = timeMs
        val calm = ((gap - SHORTEST_MS).toFloat() / (SLOW_MS - SHORTEST_MS)).coerceAtMost(1f)
        return WEAKEST + (1 - WEAKEST) * calm
    }

    private companion object {
        /** Two frames of a 60 Hz display, so about 30 ticks a second at most. */
        const val SHORTEST_MS = 32L
        const val SLOW_MS = 120L
        const val WEAKEST = 0.45f
    }
}

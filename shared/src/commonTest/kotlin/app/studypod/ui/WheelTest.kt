package app.studypod.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import app.studypod.design.PlacedSticker
import app.studypod.design.toArgbLong
import app.studypod.design.toColor
import app.studypod.formatTime
import app.studypod.ui.device.TickPacer
import app.studypod.ui.device.WheelTracker
import app.studypod.ui.device.reelRadii
import app.studypod.ui.device.stickerAt
import app.studypod.ui.screens.Hsv
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import app.studypod.ui.device.litLights
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WheelTest {
    /** Turns in steps of [stepMs], giving angles between -180 and 180 as atan2 does. Returns the notches of every step. */
    private fun turn(tracker: WheelTracker, from: Float, by: Float, degreesPerSecond: Float, stepMs: Long = 16): List<Int> {
        val steps = (abs(by) / degreesPerSecond * 1_000 / stepMs).toInt()
        tracker.start(wrap(from), 1_000)
        return (1..steps).map { tracker.move(wrap(from + by * it / steps), 1_000 + it * stepMs) }
    }

    private fun wrap(degrees: Float): Float {
        val radians = degrees * kotlin.math.PI / 180
        return (atan2(sin(radians), cos(radians)) * 180 / kotlin.math.PI).toFloat()
    }

    @Test
    fun aSlowFullTurnGivesTwentyFourNotchesEitherWay() {
        assertEquals(24, turn(WheelTracker { true }, 90f, 361f, 120f).sum())
        assertEquals(-24, turn(WheelTracker { true }, 90f, -361f, 120f).sum())
    }

    @Test
    fun aFastTurnRunsAheadOnlyWhereThatMakesSense() {
        assertTrue(turn(WheelTracker { true }, 0f, 361f, 900f).sum() > 100)
        assertEquals(24, turn(WheelTracker { false }, 0f, 361f, 900f).sum())
    }

    @Test
    fun aSteadyFastTurnDoesNotStutter() {
        // 500 degrees a second used to flip between one and three rows at a time.
        val rows = turn(WheelTracker { true }, 0f, 720f, 500f).drop(20)
        assertTrue(rows.max() - rows.min() <= 1, rows.toString())
    }

    @Test
    fun speedingUpGrowsSmoothly() {
        val totals = listOf(200f, 300f, 400f, 600f, 900f).map { turn(WheelTracker { true }, 0f, 720f, it).sum() }
        assertEquals(totals.sorted(), totals)
        assertEquals(48, totals.first(), 1)
        assertTrue(totals.last() <= 48 * 8)
    }

    private fun assertEquals(expected: Int, actual: Int, tolerance: Int) = assertTrue(abs(expected - actual) <= tolerance, "$actual")

    @Test
    fun turningBackNeedsOneNotchWhateverWasLeftOver() {
        for (leftOver in listOf(1f, 7f, 14f)) {
            val tracker = WheelTracker()
            tracker.start(0f, 0)
            assertEquals(1, tracker.move(15f + leftOver, 200))
            assertEquals(0, tracker.move(1f + leftOver, 400))
            assertEquals(-1, tracker.move(-0.5f + leftOver, 600))
        }
    }

    @Test
    fun aTremblingFingerStaysOnItsRow() {
        val tracker = WheelTracker()
        tracker.start(0f, 0)
        assertEquals(1, tracker.move(15f, 100))
        assertEquals(0, (1..50).sumOf { abs(tracker.move(if (it % 2 == 0) 15f else 13f, 100L + it * 16)) })
    }

    @Test
    fun crossingTheMiddleIsNotATurn() {
        val tracker = WheelTracker { true }
        tracker.start(0f, 0)
        tracker.move(16f, 100)
        tracker.resume(170f, 200)
        assertEquals(0, tracker.move(172f, 216))
    }

    @Test
    fun aShakyPressIsNotATurn() {
        val tracker = WheelTracker()
        tracker.start(179f, 0)
        assertEquals(0, tracker.move(-176f, 10))
        assertFalse(tracker.turning)
    }

    @Test
    fun ticksGetWeakerAndThenFewerWhenTheyComeFaster() {
        fun strengths(everyMs: Long) = TickPacer().let { pacer -> (0..30).map { pacer.strength(it * everyMs) } }
        assertTrue(strengths(200).all { it == 1f })
        assertTrue(strengths(60).drop(1).all { it != null && it < 0.8f })
        val fast = strengths(16)
        assertTrue(fast.count { it != null } in 15..17)
        assertTrue(fast.drop(1).filterNotNull().all { it >= 0.4f && it < 0.5f })
    }

    @Test
    fun tapeKeepsItsTotalArea() {
        for (progress in listOf(0f, 0.3f, 1f)) {
            val (left, right) = reelRadii(progress, 10f, 30f)
            assertEquals(1_000f, left * left + right * right, 0.5f)
        }
        assertEquals(30f, reelRadii(0f, 10f, 30f).first, 0.01f)
    }

    @Test
    fun colorsSurviveTheMixer() {
        for (color in listOf(0xFFE0361B, 0xFF1F5B4C, 0xFFFFFFFF, 0xFF000000, 0xFF2F6BE0, 0xFFFF3D9A)) {
            val back = Hsv.of(color.toColor()).toColor()
            val original: Color = color.toColor()
            assertTrue(abs(back.red - original.red) < 0.01f && abs(back.green - original.green) < 0.01f && abs(back.blue - original.blue) < 0.01f)
            assertEquals(color, original.toArgbLong())
        }
    }

    @Test
    fun findsTheTopStickerAtAnySize() {
        val stickers = listOf(PlacedSticker("low", "star", 0.5f, 0.5f), PlacedSticker("top", "star", 0.52f, 0.5f), PlacedSticker("big", "star", 0.1f, 0.1f, scale = 3f))
        for (body in listOf(Size(390f, 800f), Size(195f, 400f))) {
            assertEquals("top", stickerAt(stickers, Offset(body.width / 2, body.height / 2), body, 1f))
            assertEquals("big", stickerAt(stickers, Offset(body.width * 0.3f, body.height * 0.1f), body, 1f))
            assertEquals(null, stickerAt(stickers, Offset(body.width * 0.9f, body.height * 0.9f), body, 1f))
        }
    }

    @Test
    fun formatsTime() {
        assertEquals("0:00", formatTime(-5))
        assertEquals("4:09", formatTime(249_000))
        assertEquals("1:02:03", formatTime(3_723_000))
    }

    @Test
    fun theLastLightStaysOnUntilTheEnd() {
        assertEquals(60, litLights(1f))
        assertEquals(30, litLights(0.5f))
        assertEquals(1, litLights(0.0001f))
        assertEquals(0, litLights(0f))
    }
}

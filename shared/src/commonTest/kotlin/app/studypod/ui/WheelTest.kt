package app.studypod.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import app.studypod.design.PlacedSticker
import app.studypod.design.toArgbLong
import app.studypod.design.toColor
import app.studypod.formatTime
import app.studypod.ui.device.WheelTracker
import app.studypod.ui.device.reelRadii
import app.studypod.ui.device.stickerAt
import app.studypod.ui.screens.Hsv
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WheelTest {
    /** Turns in small steps, giving angles between -180 and 180 as atan2 does. */
    private fun turn(tracker: WheelTracker, from: Float, by: Float, stepMs: Long): Int {
        var total = 0
        val steps = (abs(by) / 2).toInt()
        tracker.start(wrap(from))
        for (i in 1..steps) total += tracker.move(wrap(from + by * i / steps), 1_000 + i * stepMs)
        return total
    }

    private fun wrap(degrees: Float): Float {
        val radians = degrees * kotlin.math.PI / 180
        return (atan2(sin(radians), cos(radians)) * 180 / kotlin.math.PI).toFloat()
    }

    @Test
    fun aSlowFullTurnGivesEighteenNotchesEitherWay() {
        assertTrue(turn(WheelTracker(), 90f, 361f, 20) in 17..18)
        assertTrue(turn(WheelTracker(), 90f, -361f, 20) in -18..-17)
    }

    @Test
    fun aFastTurnSkipsAhead() {
        assertTrue(turn(WheelTracker(), 0f, 361f, 2) > 40)
    }

    @Test
    fun aShakyPressIsNotATurn() {
        val tracker = WheelTracker()
        tracker.start(179f)
        assertEquals(0, tracker.move(-176f, 10))
        assertFalse(tracker.turning)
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
}

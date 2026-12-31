package app.studypod.core

import okio.fakefilesystem.FakeFileSystem
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClickSynthTest {
    @Test
    fun clicksAreShortAndNeverDistort() {
        for (click in ClickSound.entries) {
            val samples = ClickSynth.render(click)
            assertEquals(click.peak, samples.maxOf { abs(it) }, 0.001f)
            val loudUntil = samples.indexOfLast { abs(it) > 0.05f } * 1_000 / AmbientSynth.SAMPLE_RATE
            assertTrue(loudUntil < 10, "$click lasts $loudUntil ms")
        }
    }

    @Test
    fun writesEachClickOnce() {
        val fs = FakeFileSystem()
        val file = ClickSynth.ensure(fs, ROOT / "clicks", ClickSound.Notch)
        assertEquals(44L + ClickSynth.render(ClickSound.Notch).size * 2, fs.metadata(file).size)
        fs.write(file) { writeUtf8("kept") }
        ClickSynth.ensure(fs, ROOT / "clicks", ClickSound.Notch)
        assertEquals("kept", fs.read(file) { readUtf8() })
    }
}

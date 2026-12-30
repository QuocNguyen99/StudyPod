package app.studypod.core

import okio.BufferedSink
import okio.FileSystem
import okio.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Generates the built-in background sounds. The result repeats without an audible seam. */
object AmbientSynth {
    const val SAMPLE_RATE = 32_000
    const val SECONDS = 36
    private const val FADE_SECONDS = 4

    fun ensure(fs: FileSystem, dir: Path, ambient: Ambient): Path {
        val file = dir / "ambient-${ambient.name.lowercase()}-v1.wav"
        if (fs.exists(file)) return file
        fs.createDirectories(dir)
        val temp = dir / "${file.name}.tmp"
        fs.write(temp) { writeWav(this, render(ambient)) }
        fs.atomicMove(temp, file)
        return file
    }

    fun render(ambient: Ambient): FloatArray {
        val fade = FADE_SECONDS * SAMPLE_RATE
        val length = SECONDS * SAMPLE_RATE
        val raw = when (ambient) {
            Ambient.Rain -> rain(length + fade)
            Ambient.Waves -> waves(length + fade, length)
            Ambient.Brown -> brown(length + fade, Random(7))
        }
        // The tail is mixed into the start with equal power, so the last sample leads into the first.
        val out = raw.copyOf(length)
        for (i in 0 until fade) {
            val t = i.toFloat() / fade
            out[i] = raw[i] * sqrt(t) + raw[length + i] * sqrt(1 - t)
        }
        val peak = out.maxOf { abs(it) }.coerceAtLeast(1e-6f)
        for (i in out.indices) out[i] = out[i] / peak * 0.8f
        return out
    }

    private fun brown(size: Int, random: Random): FloatArray {
        val out = FloatArray(size)
        var level = 0f
        for (i in out.indices) {
            level = level * 0.996f + (random.nextFloat() * 2 - 1) * 0.06f
            out[i] = level
        }
        return out
    }

    private fun rain(size: Int): FloatArray {
        val random = Random(11)
        val out = FloatArray(size)
        val rumble = brown(size, Random(12))
        var low = 0f
        var previous = 0f
        for (i in out.indices) {
            val white = random.nextFloat() * 2 - 1
            low += 0.32f * (white - low)
            out[i] = (low - previous * 0.55f) * 0.30f + rumble[i] * 0.22f
            previous = low
        }
        // Single drops: short decaying tones at random moments.
        repeat(size / SAMPLE_RATE * 26) {
            val start = random.nextInt(size)
            val pitch = 900f + random.nextFloat() * 2_600f
            val gain = 0.05f + random.nextFloat().pow(3) * 0.22f
            val duration = (SAMPLE_RATE * (0.012f + random.nextFloat() * 0.03f)).toInt()
            for (n in 0 until minOf(duration, size - start)) {
                val decay = (1 - n.toFloat() / duration).pow(3)
                out[start + n] += sin(2 * PI.toFloat() * pitch * n / SAMPLE_RATE) * gain * decay
            }
        }
        return out
    }

    private fun waves(size: Int, period: Int): FloatArray {
        val random = Random(21)
        val rumble = brown(size, Random(22))
        val out = FloatArray(size)
        var low = 0f
        for (i in out.indices) {
            // Four swells per loop. A whole number of swells keeps the loop point silent.
            val phase = (i.toFloat() / period * 4) % 1f
            val swell = if (phase < 0.38f) (phase / 0.38f).pow(2) else (1 - (phase - 0.38f) / 0.62f).pow(1.7f)
            low += (0.05f + 0.30f * swell) * ((random.nextFloat() * 2 - 1) - low)
            out[i] = low * (0.06f + 0.55f * swell) + rumble[i] * (0.18f + 0.22f * swell)
        }
        return out
    }

    fun writeWav(sink: BufferedSink, samples: FloatArray) {
        val dataSize = samples.size * 2
        with(sink) {
            writeUtf8("RIFF").writeIntLe(36 + dataSize).writeUtf8("WAVE")
            writeUtf8("fmt ").writeIntLe(16).writeShortLe(1).writeShortLe(1)
            writeIntLe(SAMPLE_RATE).writeIntLe(SAMPLE_RATE * 2).writeShortLe(2).writeShortLe(16)
            writeUtf8("data").writeIntLe(dataSize)
            for (sample in samples) writeShortLe((sample.coerceIn(-1f, 1f) * 32_767).toInt())
        }
    }
}

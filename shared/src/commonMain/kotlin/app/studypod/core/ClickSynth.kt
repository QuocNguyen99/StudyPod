package app.studypod.core

import okio.FileSystem
import okio.Path
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** [pitch] in hertz. [decayMs] is how long the click takes to fade to about a third. */
enum class ClickSound(val pitch: Float, val decayMs: Float, val peak: Float) {
    Notch(3_400f, 0.9f, 0.5f),
    Key(1_900f, 2.2f, 0.8f),
}

/** Generates the clicks of the wheel and the keys: a very short knock, like the tiny speaker of the original. */
object ClickSynth {
    /** Mostly silence after the click. Some phones cut off sounds that are shorter. */
    private const val LENGTH_MS = 60

    fun ensure(fs: FileSystem, dir: Path, click: ClickSound): Path {
        val file = dir / "click-${click.name.lowercase()}-v1.wav"
        if (fs.exists(file)) return file
        fs.createDirectories(dir)
        val temp = dir / "${file.name}.tmp"
        fs.write(temp) { AmbientSynth.writeWav(this, render(click)) }
        fs.atomicMove(temp, file)
        return file
    }

    fun render(click: ClickSound): FloatArray {
        val random = Random(5)
        val perMs = AmbientSynth.SAMPLE_RATE / 1_000f
        val out = FloatArray((LENGTH_MS * perMs).toInt()) { i ->
            val tone = sin(2 * PI.toFloat() * click.pitch * i / AmbientSynth.SAMPLE_RATE)
            val noise = random.nextFloat() * 2 - 1
            (tone * 0.75f + noise * 0.25f) * exp(-i / perMs / click.decayMs)
        }
        val peak = out.maxOf { abs(it) }
        return FloatArray(out.size) { out[it] / peak * click.peak }
    }
}

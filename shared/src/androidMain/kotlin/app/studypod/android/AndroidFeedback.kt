package app.studypod.android

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition.PRIMITIVE_CLICK
import android.os.VibrationEffect.Composition.PRIMITIVE_TICK
import android.os.Vibrator
import app.studypod.core.ClickSound
import app.studypod.core.ClickSynth
import app.studypod.core.Feedback
import okio.FileSystem
import okio.IOException
import okio.Path

class AndroidFeedback(context: Context, private val fs: FileSystem, private val clickDir: Path) : Feedback {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)
    private val sounds = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val notchSound = load(ClickSound.Notch)
    private val keySound = load(ClickSound.Key)

    /** Only these can be made weaker, and they are over much sooner than the predefined effects. Many phones do not have them. */
    private val primitives = Build.VERSION.SDK_INT >= 30 &&
        vibrator.arePrimitivesSupported(PRIMITIVE_TICK, PRIMITIVE_CLICK).all { it }

    /** Android has no way to wake the motor in advance. */
    override fun prepare() = Unit

    override fun tick(sound: Boolean, haptic: Boolean, strength: Float) {
        if (sound) click(notchSound, strength)
        if (haptic) vibrate(PRIMITIVE_TICK, strength, VibrationEffect.EFFECT_TICK, 6)
    }

    override fun press(sound: Boolean, haptic: Boolean, center: Boolean) {
        if (sound) click(keySound, 1f)
        if (haptic) vibrate(PRIMITIVE_CLICK.takeIf { center }, 1f, VibrationEffect.EFFECT_CLICK, 12)
    }

    override fun release(haptic: Boolean) {
        if (haptic) vibrate(PRIMITIVE_CLICK, 0.45f, VibrationEffect.EFFECT_TICK, 6)
    }

    /** Returns 0, which plays nothing, when the phone has no room for the file. */
    private fun load(click: ClickSound): Int = try {
        sounds.load(ClickSynth.ensure(fs, clickDir, click).toString(), 1)
    } catch (_: IOException) {
        0
    }

    private fun click(id: Int, volume: Float) {
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) sounds.play(id, volume, volume, 1, 0, 1f)
    }

    /** Without a [primitive] the phone plays its own, fuller effect. */
    private fun vibrate(primitive: Int?, strength: Float, fallback: Int, fallbackMs: Long) {
        vibrator.vibrate(
            when {
                Build.VERSION.SDK_INT >= 30 && primitives && primitive != null -> VibrationEffect.startComposition().addPrimitive(primitive, strength).compose()
                Build.VERSION.SDK_INT >= 29 -> VibrationEffect.createPredefined(fallback)
                else -> VibrationEffect.createOneShot(fallbackMs, VibrationEffect.DEFAULT_AMPLITUDE)
            },
        )
    }
}

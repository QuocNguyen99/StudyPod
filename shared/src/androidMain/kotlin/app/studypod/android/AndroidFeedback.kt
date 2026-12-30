package app.studypod.android

import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import app.studypod.core.Feedback

class AndroidFeedback(context: Context) : Feedback {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(Vibrator::class.java)

    init {
        // The phone only loads its click sounds at start-up when touch sounds are switched on.
        audio.loadSoundEffects()
    }

    override fun tick(sound: Boolean, haptic: Boolean) {
        if (sound) click(0.35f)
        if (haptic) vibrate(VibrationEffect.EFFECT_TICK, 6)
    }

    override fun press(sound: Boolean, haptic: Boolean) {
        if (sound) click(0.6f)
        if (haptic) vibrate(VibrationEffect.EFFECT_CLICK, 12)
    }

    private fun click(volume: Float) {
        if (audio.ringerMode == AudioManager.RINGER_MODE_NORMAL) audio.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, volume)
    }

    private fun vibrate(effect: Int, millis: Long) {
        vibrator.vibrate(
            if (Build.VERSION.SDK_INT >= 29) VibrationEffect.createPredefined(effect)
            else VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE),
        )
    }
}

package app.studypod.ios

import app.studypod.core.Feedback
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UISelectionFeedbackGenerator

class IosFeedback : Feedback {
    private val notch = UISelectionFeedbackGenerator()
    private val button = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid)

    override fun tick(sound: Boolean, haptic: Boolean) {
        if (sound) AudioServicesPlaySystemSound(TOCK)
        if (haptic) {
            notch.selectionChanged()
            // Keeps the motor awake, so the next notch is felt without delay.
            notch.prepare()
        }
    }

    override fun press(sound: Boolean, haptic: Boolean) {
        if (sound) AudioServicesPlaySystemSound(TOCK)
        if (haptic) button.impactOccurred()
    }

    private companion object {
        /** The keyboard click. It follows the silent switch, like the phone's own keys. */
        const val TOCK = 1104u
    }
}

package app.studypod.ios

import app.studypod.core.ClickSound
import app.studypod.core.ClickSynth
import app.studypod.core.Feedback
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import okio.FileSystem
import okio.IOException
import okio.Path
import platform.AudioToolbox.AudioServicesCreateSystemSoundID
import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFURLRef
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSURL
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

/** The clicks are system sounds: they follow the silent switch and leave the music that is playing alone. */
class IosFeedback(fs: FileSystem, clickDir: Path) : Feedback {
    // The rigid style is the shortest and driest, closest to a detent.
    private val notch = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid)
    private val button = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleRigid)
    private val notchSound = register(fs, clickDir, ClickSound.Notch)
    private val keySound = register(fs, clickDir, ClickSound.Key)

    override fun prepare() {
        notch.prepare()
        button.prepare()
    }

    override fun tick(sound: Boolean, haptic: Boolean, strength: Float) {
        if (sound) AudioServicesPlaySystemSound(notchSound)
        if (haptic) {
            notch.impactOccurredWithIntensity(0.6 * strength)
            // Keeps the motor awake, so the next notch is felt without delay.
            notch.prepare()
        }
    }

    override fun press(sound: Boolean, haptic: Boolean, center: Boolean) {
        if (sound) AudioServicesPlaySystemSound(keySound)
        if (haptic) {
            button.impactOccurred()
            button.prepare()
        }
    }

    override fun release(haptic: Boolean) {
        if (haptic) button.impactOccurredWithIntensity(0.4)
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun register(fs: FileSystem, dir: Path, click: ClickSound): UInt {
        val path = try {
            ClickSynth.ensure(fs, dir, click)
        } catch (_: IOException) {
            return KEYBOARD_CLICK
        }
        return memScoped {
            val id = alloc<UIntVar>()
            @Suppress("UNCHECKED_CAST")
            val url = CFBridgingRetain(NSURL.fileURLWithPath(path.toString())) as CFURLRef?
            val status = AudioServicesCreateSystemSoundID(url, id.ptr)
            CFRelease(url)
            if (status == 0) id.value else KEYBOARD_CLICK
        }
    }

    private companion object {
        /** Built into iOS. Used when the phone has no room for our own clicks. */
        const val KEYBOARD_CLICK = 1104u
    }
}

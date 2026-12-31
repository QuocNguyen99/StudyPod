package app.studypod.ui.device

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** What the wheel shows of the finger on it. */
class WheelMotion(private val scope: CoroutineScope) {
    private val sinking = Animatable(0f)
    private var sink: Job? = null
    private val dipping = Animatable(0f)
    private var dip: Job? = null

    /** How far the middle button is down, from 0 to 1. It swings a little past 0 when it is let go. */
    val depth: Float get() = sinking.value

    /** How far the ring gives way under the finger, from 0 to 1. Calmer than the button: it does not bounce. */
    val ringDepth: Float get() = dipping.value

    /** The key on the ring that is pushed. */
    var pressed by mutableStateOf<PodKey?>(null)
        private set

    /** Where the finger is on the ring. */
    var finger by mutableStateOf<Offset?>(null)
        private set

    /** Degrees the ring has turned. */
    var spin by mutableFloatStateOf(0f)
        private set

    // Glass cannot give way, so the eye has to see what a finger would feel.
    fun centerDown() {
        sink?.cancel()
        sink = scope.launch { sinking.animateTo(1f, tween(45)) }
    }

    fun centerUp() {
        val down = sink
        sink = scope.launch {
            // Even the quickest tap is seen to go all the way down.
            down?.join()
            sinking.animateTo(0f, spring(0.42f, 700f))
        }
    }

    fun touch(key: PodKey?, at: Offset) {
        if (finger == null) {
            dip?.cancel()
            dip = scope.launch { dipping.animateTo(1f, tween(90)) }
        }
        pressed = key
        finger = at
    }

    fun turn(degrees: Float) {
        spin += degrees
    }

    fun lift() {
        if (finger != null) {
            val down = dip
            dip = scope.launch {
                down?.join()
                dipping.animateTo(0f, tween(220))
            }
        }
        pressed = null
        finger = null
    }
}

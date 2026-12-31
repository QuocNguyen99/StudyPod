package app.studypod.ui.device

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.em
import app.studypod.Strings
import app.studypod.design.Finish
import app.studypod.design.LocalType
import app.studypod.design.PodModel
import app.studypod.design.Skin
import app.studypod.ui.PodIcon

enum class PodKey { Menu, Next, Previous, PlayPause, Center }

@Composable
fun PodWheel(
    skin: Skin,
    /** Null on a miniature, which is only painted. */
    controls: PodControls?,
    modifier: Modifier = Modifier,
    /** How much of the ring of lights around the wheel is lit. Null leaves the ring away. */
    dial: Float? = null,
) {
    val current by rememberUpdatedState(controls)
    fun key(key: PodKey) = current?.onKey?.invoke(key)
    val scope = rememberCoroutineScope()
    val motion = remember { WheelMotion(scope) }
    val glow by animateFloatAsState(if (motion.finger != null) 1f else 0f, tween(180))
    var lastFinger by remember { mutableStateOf(Offset.Zero) }
    motion.finger?.let { lastFinger = it }
    val measurer = rememberTextMeasurer()
    val label = LocalType.current.label.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = 0.06.em)
    val model = skin.model
    val centerShare = if (model == PodModel.Pebble) 0.40f else 0.36f

    val touch = if (controls == null) {
        Modifier
    } else {
        Modifier
            .semantics {
                contentDescription = Strings.WHEEL
                onClick(Strings.WHEEL_SELECT) { current?.onCenterDown?.invoke(); key(PodKey.Center); true }
                customActions = listOf(
                    CustomAccessibilityAction(Strings.WHEEL_NEXT_ITEM) { current?.onTurn?.invoke(1); true },
                    CustomAccessibilityAction(Strings.WHEEL_PREVIOUS_ITEM) { current?.onTurn?.invoke(-1); true },
                    CustomAccessibilityAction(Strings.WHEEL_MENU) { key(PodKey.Menu); true },
                    CustomAccessibilityAction(Strings.PLAY_PAUSE) { key(PodKey.PlayPause); true },
                    CustomAccessibilityAction(Strings.NEXT_SONG) { key(PodKey.Next); true },
                    CustomAccessibilityAction(Strings.PREVIOUS_SONG) { key(PodKey.Previous); true },
                )
            }
            .pointerInput(model) { wheelGestures(centerShare, labelled = model != PodModel.Brick, motion) { current } }
    }
    if (skin.finish == Finish.Pixel) {
        PixelWheel(skin, motion, dial, centerShare, modifier.then(touch))
        return
    }
    Box(modifier.then(touch)) {
        Canvas(Modifier.fillMaxSize()) {
            if (dial != null) drawDial(dial, skin)
            groove(motion.ringDepth)
        }
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = 1 - RING_DIP * motion.ringDepth
                scaleY = scaleX
            },
        ) {
            ring(skin, motion.spin)
            ringShade(motion.ringDepth)
            if (glow > 0f) touchGlow(lastFinger, glow, skin, centerShare)
            if (model != PodModel.Brick) labels(skin, measurer, label, motion.pressed)
        }
        Canvas(Modifier.fillMaxSize()) { centerButton(skin, motion.depth, centerShare) }
    }
}

/** The ring gets this much smaller when it is down. Just enough to be noticed. */
private const val RING_DIP = 0.013f

/** The four round keys above the wheel of [PodModel.Brick]. */
internal val transportKeys = listOf(
    PodKey.Previous to PodIcon.Previous,
    PodKey.Menu to null,
    PodKey.PlayPause to PodIcon.PlayPause,
    PodKey.Next to PodIcon.Next,
)

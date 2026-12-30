package app.studypod.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One icon family: 24 by 24, drawn with round 2 unit lines unless [filled]. */
enum class PodIcon(data: String, val filled: Boolean = false) {
    Play("M7,4.5 C7,3.6 8,3.1 8.8,3.6 L20,11 C20.7,11.5 20.7,12.5 20,13 L8.8,20.4 C8,20.9 7,20.4 7,19.5 Z", true),
    Pause("M7,4 H9.5 C10,4 10.5,4.5 10.5,5 V19 C10.5,19.5 10,20 9.5,20 H7 C6.5,20 6,19.5 6,19 V5 C6,4.5 6.5,4 7,4 Z M14.5,4 H17 C17.5,4 18,4.5 18,5 V19 C18,19.5 17.5,20 17,20 H14.5 C14,20 13.5,19.5 13.5,19 V5 C13.5,4.5 14,4 14.5,4 Z", true),
    PlayPause("M2,5.6 V18.4 L12,12 Z M14,5.5 H16.6 V18.5 H14 Z M19,5.5 H21.6 V18.5 H19 Z", true),
    Next("M2.5,6 L11,12 L2.5,18 Z M11,6 L19.5,12 L11,18 Z M19.5,6 H21.8 V18 H19.5 Z", true),
    Previous("M21.5,6 L13,12 L21.5,18 Z M13,6 L4.5,12 L13,18 Z M4.5,6 H2.2 V18 H4.5 Z", true),
    Lock("M7,11 V8 A5,5 0 0,1 17,8 V11 M6,11 H18 C19,11 19.5,11.6 19.5,12.5 V19 C19.5,20 19,20.5 18,20.5 H6 C5,20.5 4.5,20 4.5,19 V12.5 C4.5,11.6 5,11 6,11 Z M12,14.8 V17"),
    Timer("M12,7 A7,7 0 1,0 12,21 A7,7 0 1,0 12,7 Z M12,10.5 V14 L14.4,15.6 M9.5,3 H14.5 M12,3 V7"),
    Note("M9,18 V5.5 L19.5,3.5 V16 M9,18 A2.8,2.8 0 1,1 3.4,18 A2.8,2.8 0 1,1 9,18 Z M19.5,16 A2.8,2.8 0 1,1 13.9,16 A2.8,2.8 0 1,1 19.5,16 Z"),
    Brush("M20.5,3.5 C17,4 11,9.5 9.5,12.5 L11.5,14.5 C14.5,13 20,7 20.5,3.5 Z M8.8,13.4 C6.5,13.2 5,15 5,17 C5,18.6 4,19.6 3,20 C6.5,21.4 11,20 10.8,15.6"),
    Plus("M12,5 V19 M5,12 H19"),
    Minus("M5,12 H19"),
    Close("M6,6 L18,18 M18,6 L6,18"),
    Back("M14.5,5 L7.5,12 L14.5,19"),
    Forward("M9.5,5 L16.5,12 L9.5,19"),
    Up("M5,14.5 L12,7.5 L19,14.5"),
    Check("M4.5,12.5 L10,18 L19.5,6.5"),
    Shuffle("M3,7 H6.5 C11,7 12.5,17 17,17 H20.5 M3,17 H6.5 C8.4,17 9.8,15.2 11,13 M13,10.6 C14.1,8.6 15.3,7 17,7 H20.5 M18,4.2 L20.8,7 L18,9.8 M18,14.2 L20.8,17 L18,19.8"),
    Repeat("M4,11 V10 C4,8 5.5,6.5 7.5,6.5 H19.5 M17,3.8 L19.8,6.5 L17,9.2 M20,13 V14 C20,16 18.5,17.5 16.5,17.5 H4.5 M7,14.8 L4.2,17.5 L7,20.2"),
    Volume("M4,9.5 V14.5 H7.5 L12,18.5 V5.5 L7.5,9.5 Z M15.2,9 C16.8,10.6 16.8,13.4 15.2,15 M17.8,6.4 C20.9,9.5 20.9,14.5 17.8,17.6"),
    Trash("M4.5,7 H19.5 M9.5,7 V4.5 H14.5 V7 M6.5,7 L7.4,20 H16.6 L17.5,7 M10.3,10.5 V16.5 M13.7,10.5 V16.5"),
    Edit("M4.5,19.5 L5.4,15.6 L16,5 C16.8,4.2 18,4.2 18.8,5 C19.6,5.8 19.6,7 18.8,7.8 L8.2,18.4 Z M14,7 L16.8,9.8"),
    Image("M5,4.5 H19 C20,4.5 20.5,5 20.5,6 V18 C20.5,19 20,19.5 19,19.5 H5 C4,19.5 3.5,19 3.5,18 V6 C3.5,5 4,4.5 5,4.5 Z M4,17 L9,12 L13,16 L15.5,13.5 L20,18 M15.5,9 A1.3,1.3 0 1,1 15.4,9 Z"),
    ;

    val path: Path by lazy {
        PathParser().parsePathString(data).toPath().apply { if (filled) fillType = PathFillType.NonZero }
    }
}

fun DrawScope.drawIcon(icon: PodIcon, color: Color, topLeft: Offset = Offset.Zero, side: Float = size.minDimension) {
    translate(topLeft.x, topLeft.y) {
        scale(side / 24f, side / 24f, Offset.Zero) {
            if (icon.filled) {
                drawPath(icon.path, color)
            } else {
                drawPath(icon.path, color, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Decorative: the control around it carries the text for screen readers. */
@Composable
fun Icon(icon: PodIcon, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawIcon(icon, color) }
}

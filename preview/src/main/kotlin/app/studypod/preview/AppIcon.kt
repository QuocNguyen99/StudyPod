package app.studypod.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import app.studypod.design.Desk

// The same outlines as ic_launcher_foreground.xml: a study ticket of 25 minutes.
private const val TICKET = "M37,31 h34 a4,4 0 0 1 4,4 v23.8 a3.2,3.2 0 0 0 0,6.4 v7.8 a4,4 0 0 1 -4,4 h-34 a4,4 0 0 1 -4,-4 v-7.8 a3.2,3.2 0 0 0 0,-6.4 v-23.8 a4,4 0 0 1 4,-4 z"
private const val DIGITS = "M41.9,36.6 L41.9,39.3 L40.7,39.3 L40.7,42 L44.3,42 L44.3,39.3 L49.1,39.3 L49.1,44.7 L46.7,44.7 L46.7,47.4 L44.3,47.4 L44.3,50.1 L41.9,50.1 L41.9,52.8 L40.7,52.8 L40.7,55.5 L52.7,55.5 L52.7,52.8 L46.7,52.8 L46.7,50.1 L49.1,50.1 L49.1,47.4 L51.5,47.4 L51.5,44.7 L52.7,44.7 L52.7,39.3 L51.5,39.3 L51.5,36.6 z M55.3,36.6 L55.3,44.7 L63.7,44.7 L63.7,52.8 L58.9,52.8 L58.9,50.1 L55.3,50.1 L55.3,52.8 L56.5,52.8 L56.5,55.5 L66.1,55.5 L66.1,52.8 L67.3,52.8 L67.3,44.7 L66.1,44.7 L66.1,42 L58.9,42 L58.9,39.3 L67.3,39.3 L67.3,36.6 z"
private const val TEAR = "M38.9,61.6 h2.2 v0.8 h-2.2 z M42.9,61.6 h2.2 v0.8 h-2.2 z M46.9,61.6 h2.2 v0.8 h-2.2 z M50.9,61.6 h2.2 v0.8 h-2.2 z M54.9,61.6 h2.2 v0.8 h-2.2 z M58.9,61.6 h2.2 v0.8 h-2.2 z M62.9,61.6 h2.2 v0.8 h-2.2 z M66.9,61.6 h2.2 v0.8 h-2.2 z"
private const val STRIP = "M41.1,66.8 h25.8 a2.6,2.6 0 0 1 0,5.2 h-25.8 a2.6,2.6 0 0 1 0,-5.2 z"

/** The picture of the iOS app icon. */
@Composable
internal fun AppIcon() = Canvas(Modifier.fillMaxSize()) {
    drawRect(Brush.linearGradient(listOf(Color(0xFF2A7561), Color(0xFF17483C))))
    fun outline(data: String) = PathParser().parsePathString(data).toPath()
    // The Android drawing is 108 units wide, of which a launcher shows about the inner 72.
    scale(size.width / 72f, Offset.Zero) {
        translate(-18f, -18f) {
            rotate(-9f, Offset(54f, 54f)) {
                translate(0f, 1.8f) { drawPath(outline(TICKET), Color.Black.copy(alpha = 0.25f)) }
                drawPath(outline(TICKET), Desk.paper)
                drawPath(outline(DIGITS), Desk.ink)
                drawPath(outline(TEAR), Desk.inkSoft)
                drawPath(outline(STRIP), Desk.tomato)
            }
        }
    }
}

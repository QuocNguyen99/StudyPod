package app.studypod.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.core.TicketStub
import app.studypod.design.Desk
import app.studypod.design.LocalType
import app.studypod.ui.Text

/** Every session leaves the torn stub of its ticket on the desk, so the day's work can be seen lying there. */
@Composable
fun StubPile(stubs: List<TicketStub>, modifier: Modifier = Modifier) {
    if (stubs.isEmpty()) return
    val total = stubs.sumOf { it.minutes }
    val type = LocalType.current
    Column(modifier.clearAndSetSemantics { contentDescription = Strings.stubsSpoken(stubs.size, total) }) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Text(Strings.STUBS_TODAY, type.label, Desk.onMatSoft)
            Text(Strings.minutes(total), type.label, Desk.butter)
        }
        Spacer(Modifier.height(8.dp))
        // The oldest ones lie under the pile when there is no more room.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stubs.takeLast(SHOWN).forEachIndexed { index, stub -> StubPaper(stub, Modifier.rotate(TILT[index % TILT.size])) }
        }
    }
}

@Composable
private fun StubPaper(stub: TicketStub, modifier: Modifier) {
    val type = LocalType.current
    Column(
        modifier.size(56.dp, 62.dp).drawBehind {
            val teeth = 7
            val step = size.width / teeth
            val depth = 4.dp.toPx()
            val outline = Path().apply {
                moveTo(0f, depth)
                repeat(teeth) {
                    lineTo((it + 0.5f) * step, 0f)
                    lineTo((it + 1) * step, depth)
                }
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            translate(0f, 3.dp.toPx()) { drawPath(outline, Color.Black.copy(alpha = 0.24f)) }
            drawPath(outline, if (stub.completed) Desk.paper else Desk.paperEdge)
            // The printed edge of the ticket it was torn from.
            drawLine(if (stub.completed) Desk.tomato else Desk.inkSoft, Offset(0f, size.height), Offset(size.width, size.height), 4.dp.toPx())
        }.padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stub.minutes.toString(), type.pixelLarge, Desk.ink, maxLines = 1)
        Text(if (stub.completed) Strings.STUB_DONE else Strings.MINUTES, type.pixelSmall, if (stub.completed) Desk.tomato else Desk.inkSoft, maxLines = 1)
    }
}

private const val SHOWN = 5
private val TILT = listOf(-3f, 2f, -1.5f, 3.5f, -2.5f)

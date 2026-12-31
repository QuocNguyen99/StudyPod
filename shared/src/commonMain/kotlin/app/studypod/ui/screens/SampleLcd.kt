package app.studypod.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import app.studypod.Strings
import app.studypod.design.LcdTheme
import app.studypod.design.LocalType
import app.studypod.design.colors
import app.studypod.ui.Artwork
import app.studypod.ui.Text
import app.studypod.ui.device.LcdPanel

/** What a miniature shows on its screen. */
@Composable
fun SampleLcd(theme: LcdTheme, modifier: Modifier) = LcdPanel(theme, modifier) { colors ->
    val type = LocalType.current
    Column(Modifier.fillMaxSize().padding(18.dp), Arrangement.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(null, "Side A", Modifier.size(116.dp), colors.text.takeIf { colors.mono })
            Spacer(Modifier.width(18.dp))
            Column {
                Text("Side A", if (colors.pixel) type.pixelLarge else type.title, colors.text)
                Text(Strings.APP, if (colors.pixel) type.pixel else type.body, colors.textSoft)
            }
        }
        Spacer(Modifier.height(24.dp))
        Spacer(
            Modifier.fillMaxWidth().height(10.dp).drawBehind {
                drawRect(colors.text.copy(alpha = 0.18f))
                drawRect(colors.selection, size = Size(size.width * 0.4f, size.height))
            },
        )
    }
}

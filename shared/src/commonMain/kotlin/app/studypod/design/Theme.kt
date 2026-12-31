package app.studypod.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.studypod.res.Res
import app.studypod.res.be_vietnam_pro_extrabold
import app.studypod.res.be_vietnam_pro_medium
import app.studypod.res.be_vietnam_pro_semibold
import app.studypod.res.vt323
import org.jetbrains.compose.resources.Font

/** Colours of the desk around the player: a green cutting mat, paper and a tomato marker. */
object Desk {
    val mat = Color(0xFF1F5B4C)
    val matDark = Color(0xFF174639)
    val matLine = Color(0x33D9F2E4)
    val paper = Color(0xFFFBF6EA)
    val paperEdge = Color(0xFFE6DDC8)
    val ink = Color(0xFF1C2321)
    val inkSoft = Color(0xFF55605B)
    val tomato = Color(0xFFD93A1E)
    val butter = Color(0xFFFFD75E)
    val onMat = Color(0xFFF3FAF5)
    val onMatSoft = Color(0xFFC4DDD1)
}

@Immutable
class PodType(pixel: FontFamily, text: FontFamily) {
    val pixelHuge = TextStyle(fontFamily = pixel, fontSize = 76.sp, lineHeight = 72.sp)
    val pixelLarge = TextStyle(fontFamily = pixel, fontSize = 34.sp, lineHeight = 34.sp)
    val pixel = TextStyle(fontFamily = pixel, fontSize = 21.sp, lineHeight = 23.sp)
    val pixelSmall = TextStyle(fontFamily = pixel, fontSize = 17.sp, lineHeight = 19.sp)
    val title = TextStyle(fontFamily = text, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.01).em)
    val heading = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp)
    val body = TextStyle(fontFamily = text, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp)
    val small = TextStyle(fontFamily = text, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)
    val label = TextStyle(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp)
}

val LocalType = staticCompositionLocalOf<PodType> { error("PodTheme is missing") }

@Composable
fun PodTheme(content: @Composable () -> Unit) {
    val type = PodType(
        pixel = FontFamily(Font(Res.font.vt323)),
        text = FontFamily(
            Font(Res.font.be_vietnam_pro_medium, FontWeight.Medium),
            Font(Res.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
            Font(Res.font.be_vietnam_pro_extrabold, FontWeight.ExtraBold),
        ),
    )
    CompositionLocalProvider(LocalType provides type, content = content)
}

/** Colours inside the player's screen. */
@Immutable
class LcdColors(
    val background: Color,
    val backgroundEnd: Color,
    val text: Color,
    val textSoft: Color,
    val bar: Color,
    val barText: Color,
    val selection: Color,
    val selectionEnd: Color,
    val selectionText: Color,
    /** One-colour screens use the pixel font, no artwork colours and a visible dot grid. */
    val mono: Boolean,
    /** Full colour, but with the letters and square corners of an old video game. */
    val pixel: Boolean = mono,
)

val LcdTheme.colors: LcdColors
    get() = when (this) {
        LcdTheme.Day -> LcdColors(
            Color(0xFFFDFDFB), Color(0xFFEDF0F2), Color(0xFF15191C), Color(0xFF5A636A), Color(0xFFE2E6EA), Color(0xFF15191C),
            Color(0xFF2F7BEA), Color(0xFF1557C0), Color.White, mono = false,
        )
        LcdTheme.Night -> LcdColors(
            Color(0xFF17151F), Color(0xFF0B0A10), Color(0xFFF4F1FA), Color(0xFFB0A9C2), Color(0xFF25222F), Color(0xFFF4F1FA),
            Color(0xFFFFC23D), Color(0xFFFF9F1C), Color(0xFF1B1408), mono = false,
        )
        LcdTheme.Moss -> LcdColors(
            Color(0xFFC3D19A), Color(0xFFAFC084), Color(0xFF1F2A14), Color(0xFF3B4A28), Color(0xFFB5C48B), Color(0xFF1F2A14),
            Color(0xFF26331A), Color(0xFF26331A), Color(0xFFD3E0AC), mono = true,
        )
        LcdTheme.Ice -> LcdColors(
            Color(0xFFCFE3FA), Color(0xFFB4CFF0), Color(0xFF14264A), Color(0xFF34497A), Color(0xFFBED6F4), Color(0xFF14264A),
            Color(0xFF1B3266), Color(0xFF1B3266), Color(0xFFE3EFFD), mono = true,
        )
        LcdTheme.Candy -> LcdColors(
            Color(0xFFFFF3F8), Color(0xFFFFDDEB), Color(0xFF4A1230), Color(0xFF8A4567), Color(0xFFFFCFE1), Color(0xFF4A1230),
            Color(0xFFD62E7C), Color(0xFFB81E66), Color.White, mono = false,
        )
        LcdTheme.PixelDay -> LcdColors(
            Color(0xFFFFF6DC), Color(0xFFFFF6DC), Color(0xFF3A2A4D), Color(0xFF6F5A85), Color(0xFFFFD98A), Color(0xFF3A2A4D),
            Color(0xFF2F7D4F), Color(0xFF2F7D4F), Color.White, mono = false, pixel = true,
        )
        LcdTheme.PixelNight -> LcdColors(
            Color(0xFF1B1B3A), Color(0xFF1B1B3A), Color(0xFFF4F0FF), Color(0xFFA9A6D6), Color(0xFF34346B), Color(0xFFF4F0FF),
            Color(0xFFFFC857), Color(0xFFFFC857), Color(0xFF1B1B3A), mono = false, pixel = true,
        )
        LcdTheme.PixelPink -> LcdColors(
            Color(0xFFFFE9F1), Color(0xFFFFE9F1), Color(0xFF5B1A44), Color(0xFF8A4570), Color(0xFFFFBDD5), Color(0xFF5B1A44),
            Color(0xFFCF2F78), Color(0xFFCF2F78), Color.White, mono = false, pixel = true,
        )
    }

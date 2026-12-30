package app.studypod.design

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

/** The body shapes. All four are original designs that share the idea of a wheel under a small screen. */
@Serializable
enum class PodModel {
    /** Wide ring with the labels printed on it. */
    Classic,

    /** Soft pebble: very round screen and a domed wheel with grip dots. */
    Pebble,

    /** Boxy, with four round keys above a plain wheel. */
    Brick,

    /** Has a small cassette window between the screen and a knurled jog wheel. */
    Deck,
}

@Serializable
enum class Finish { Glossy, Brushed, Clear, Glitter, Matte }

@Serializable
enum class LcdTheme { Day, Night, Moss, Ice, Candy }

@Serializable
enum class Trim { None, Pearls, Gems, Lace, Hearts, Stitch }

/** [x] and [y] are fractions of the body, so a decoration keeps its place on every phone size. */
@Serializable
data class PlacedSticker(
    val id: String,
    val art: String,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    /** File name of the user's own picture, shown as a small instant photo instead of [art]. */
    val photo: String? = null,
)

/** Colours are ARGB numbers because Compose colours cannot be stored directly. */
@Serializable
data class Skin(
    val model: PodModel = PodModel.Classic,
    val finish: Finish = Finish.Glossy,
    val body: Long,
    val bodyEnd: Long = body,
    val wheel: Long,
    val wheelEnd: Long = wheel,
    val button: Long,
    val lcd: LcdTheme = LcdTheme.Day,
    val trim: Trim = Trim.None,
    val trimColor: Long = 0xFFFFF6EA,
    val charm: String? = null,
    val engraving: String = "",
    val stickers: List<PlacedSticker> = emptyList(),
)

fun Long.toColor(): Color = Color(this)

fun Color.toArgbLong(): Long {
    fun channel(value: Float) = (value * 255f + 0.5f).toLong().coerceIn(0, 255)
    return (channel(alpha) shl 24) or (channel(red) shl 16) or (channel(green) shl 8) or channel(blue)
}

class SkinPreset(val name: String, val skin: Skin)

private fun sticker(art: String, x: Float, y: Float, scale: Float = 1f, rotation: Float = 0f) =
    PlacedSticker("$art-$x-$y", art, x, y, scale, rotation)

val SkinPresets: List<SkinPreset> = listOf(
    SkinPreset(
        "Kem sữa",
        Skin(
            body = 0xFFF7F1E6, bodyEnd = 0xFFE6DCCB, wheel = 0xFFFFFFFF, wheelEnd = 0xFFEDE7DC, button = 0xFFF3ECDF,
            lcd = LcdTheme.Day, charm = "star",
            stickers = listOf(sticker("daisy", 0.12f, 0.93f, 1.1f, -14f), sticker("sparkle", 0.11f, 0.52f, 0.7f, 10f)),
        ),
    ),
    SkinPreset(
        "Đêm disco",
        Skin(
            finish = Finish.Glitter, body = 0xFF2A2350, bodyEnd = 0xFF0F0D22, wheel = 0xFFFF3D9A, wheelEnd = 0xFFB5127A,
            button = 0xFF1B1738, lcd = LcdTheme.Night, trim = Trim.Gems, trimColor = 0xFFBFD8FF, charm = "disco",
            stickers = listOf(
                sticker("sparkle", 0.12f, 0.52f, 1.2f, 0f), sticker("sparkle", 0.90f, 0.90f, 0.8f, 20f),
                sticker("planet", 0.13f, 0.92f, 1.2f, -16f),
            ),
        ),
    ),
    SkinPreset(
        "Thạch xanh",
        Skin(
            model = PodModel.Pebble, finish = Finish.Clear, body = 0xFF35C7E8, bodyEnd = 0xFF1C7FC4,
            wheel = 0xFFF4FBFF, wheelEnd = 0xFFCBE7F5, button = 0xFF35C7E8, lcd = LcdTheme.Ice, charm = "fish",
            stickers = listOf(sticker("cloud", 0.86f, 0.93f, 1.1f, 6f)),
        ),
    ),
    SkinPreset(
        "Dâu sữa",
        Skin(
            model = PodModel.Pebble, finish = Finish.Glossy, body = 0xFFFFB8CF, bodyEnd = 0xFFFF8FB3,
            wheel = 0xFFFFF5F8, wheelEnd = 0xFFFFDCE7, button = 0xFFFF9CBB, lcd = LcdTheme.Candy,
            trim = Trim.Pearls, trimColor = 0xFFFFF6EA, charm = "strawberry",
            stickers = listOf(
                sticker("bow", 0.14f, 0.52f, 1.2f, -18f), sticker("strawberry", 0.88f, 0.93f, 1f, 14f),
                sticker("heart", 0.12f, 0.93f, 0.9f, -12f),
            ),
        ),
    ),
    SkinPreset(
        "Cục gạch",
        Skin(
            model = PodModel.Brick, finish = Finish.Matte, body = 0xFFC9C5BA, bodyEnd = 0xFFB3AEA1, wheel = 0xFFDAD7CE,
            wheelEnd = 0xFFC4C0B5, button = 0xFFFF5A36, lcd = LcdTheme.Moss, engraving = "NO. 07",
            stickers = listOf(sticker("smiley", 0.88f, 0.94f, 0.9f, 12f)),
        ),
    ),
    SkinPreset(
        "Băng mùa hè",
        Skin(
            model = PodModel.Deck, finish = Finish.Glossy, body = 0xFFFFC23D, bodyEnd = 0xFFFF8A2B, wheel = 0xFF2C2A33,
            wheelEnd = 0xFF17161C, button = 0xFFFF5A36, lcd = LcdTheme.Night, charm = "cherry",
            stickers = listOf(sticker("daisy", 0.13f, 0.94f, 1f, 0f), sticker("flame", 0.89f, 0.94f, 0.9f, 8f)),
        ),
    ),
    SkinPreset(
        "Bạc xước",
        Skin(
            finish = Finish.Brushed, body = 0xFFD5D9DE, bodyEnd = 0xFF9AA1AB, wheel = 0xFF23262B, wheelEnd = 0xFF111317,
            button = 0xFFB9BFC7, lcd = LcdTheme.Day, engraving = "side a / side b",
        ),
    ),
    SkinPreset(
        "Rừng rêu",
        Skin(
            model = PodModel.Deck, finish = Finish.Matte, body = 0xFF5F7F4F, bodyEnd = 0xFF3D5836, wheel = 0xFFF0E7CF,
            wheelEnd = 0xFFD9CDAC, button = 0xFF3D5836, lcd = LcdTheme.Moss, trim = Trim.Stitch, trimColor = 0xFFF0E7CF,
            charm = "mushroom",
            stickers = listOf(sticker("mushroom", 0.13f, 0.93f, 1.1f, -8f), sticker("clover", 0.88f, 0.94f, 0.9f, 14f)),
        ),
    ),
    SkinPreset(
        "Tím ren",
        Skin(
            finish = Finish.Glossy, body = 0xFFB9A2F2, bodyEnd = 0xFF7E62D6, wheel = 0xFFF3EDFF, wheelEnd = 0xFFD6C8FA,
            button = 0xFF9A80E6, lcd = LcdTheme.Candy, trim = Trim.Lace, trimColor = 0xFFFFFFFF, charm = "butterfly",
            stickers = listOf(sticker("butterfly", 0.13f, 0.52f, 1.2f, -16f), sticker("moon", 0.12f, 0.92f, 1f, -10f)),
        ),
    ),
    SkinPreset(
        "Chanh điện",
        Skin(
            model = PodModel.Brick, finish = Finish.Clear, body = 0xFFB6F02C, bodyEnd = 0xFF6DC21B, wheel = 0xFF20251A,
            wheelEnd = 0xFF0F120B, button = 0xFFFFFFFF, lcd = LcdTheme.Night, charm = "bolt",
            stickers = listOf(sticker("bolt", 0.12f, 0.94f, 1f, -8f)),
        ),
    ),
)

package app.studypod.design

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** One painted shape. Coordinates are in a 100 by 100 square. */
class ArtLayer(
    val path: Path,
    val brush: Brush,
    /** Zero fills the path, anything else draws it as a line of that width. */
    val line: Float = 0f,
    /** Whether the shape belongs to the outer edge, which gets the white die-cut border. */
    val edge: Boolean = false,
)

class StickerArt(val id: String, val name: String, val pack: StickerPack, build: () -> List<ArtLayer>) {
    val layers: List<ArtLayer> by lazy(build)
}

enum class StickerPack(val title: String) { Y2K("Y2K"), Cute("Dễ thương"), Snack("Đồ ăn"), Pixel("Pixel"), Season("Mùa và lễ") }

private val cream = Color(0xFFFFFBF2)

internal fun svg(data: String): Path = PathParser().parsePathString(data).toPath()
internal fun solid(color: Long) = Brush.linearGradient(listOf(Color(color), Color(color)))
internal fun fade(top: Long, bottom: Long) =
    Brush.linearGradient(listOf(Color(top), Color(bottom)), Offset(20f, 5f), Offset(75f, 95f))

private val chrome = Brush.linearGradient(
    0f to Color(0xFFFFFFFF), 0.22f to Color(0xFFB8C4D6), 0.42f to Color(0xFFF6F9FF), 0.55f to Color(0xFF7E8CA6),
    0.72f to Color(0xFFDDE6F5), 1f to Color(0xFF8F9BB8), start = Offset(15f, 5f), end = Offset(80f, 95f),
)

internal fun circle(x: Float, y: Float, r: Float) =
    svg("M${x - r},$y a$r,$r 0 1,0 ${r * 2},0 a$r,$r 0 1,0 ${-r * 2},0 Z")

internal fun oval(x: Float, y: Float, rx: Float, ry: Float) =
    svg("M${x - rx},$y a$rx,$ry 0 1,0 ${rx * 2},0 a$rx,$ry 0 1,0 ${-rx * 2},0 Z")

internal fun shape(path: Path, brush: Brush) = ArtLayer(path, brush, edge = true)
internal fun fill(path: Path, brush: Brush) = ArtLayer(path, brush)
internal fun line(data: String, color: Long, width: Float) = ArtLayer(svg(data), solid(color), width)

internal fun ring(count: Int, distance: Float, make: (Float, Float) -> Path): List<Path> = List(count) {
    val angle = 2 * PI * it / count - PI / 2
    make(50f + distance * cos(angle).toFloat(), 50f + distance * sin(angle).toFloat())
}

/** Builds pixel art from rows of characters. Every character of [colors] is one colour, a dot is empty. */
internal fun pixels(rows: List<String>, colors: Map<Char, Long>): List<ArtLayer> {
    val columns = rows.maxOf { it.length }
    val size = 88f / maxOf(columns, rows.size)
    val left = 50f - columns * size / 2
    val top = 50f - rows.size * size / 2
    return colors.map { (key, color) ->
        val path = Path()
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, cell ->
                if (cell == key) {
                    val l = left + x * size
                    val t = top + y * size
                    // A hair of overlap hides the seams between neighbouring squares.
                    path.addRect(Rect(l, t, l + size + 0.3f, t + size + 0.3f))
                }
            }
        }
        shape(path, solid(color))
    }
}

val StickerCatalog: List<StickerArt> = listOf(
    StickerArt("sparkle", "Lấp lánh", StickerPack.Y2K) {
        listOf(
            shape(svg("M50,2 C54,34 66,46 98,50 C66,54 54,66 50,98 C46,66 34,54 2,50 C34,46 46,34 50,2 Z"), chrome),
            fill(svg("M50,18 C52,40 60,48 82,50 C60,50 52,46 50,18 Z"), solid(0xCCFFFFFF)),
        )
    },
    StickerArt("star", "Sao bóng", StickerPack.Y2K) {
        val star = "M50,8 C54,8 60,30 64,34 C68,38 91,38 92,42 C93,47 74,58 72,63 C70,68 80,88 76,91 C72,94 55,79 50,79 " +
            "C45,79 28,94 24,91 C20,88 30,68 28,63 C26,58 7,47 8,42 C9,38 32,38 36,34 C40,30 46,8 50,8 Z"
        listOf(
            shape(svg(star), fade(0xFFFFE77A, 0xFFFF9D2E)),
            fill(svg("M46,20 C42,32 38,41 22,43 C34,45 44,42 46,20 Z"), solid(0xD9FFFFFF)),
        )
    },
    StickerArt("heart", "Tim bóng", StickerPack.Y2K) {
        listOf(
            shape(svg("M50,90 C20,68 6,50 8,32 C10,14 36,8 50,30 C64,8 90,14 92,32 C94,50 80,68 50,90 Z"), fade(0xFFFF7FA8, 0xFFD91C5C)),
            fill(svg("M20,34 C20,24 30,20 36,24 C28,26 24,32 24,42 C21,40 20,38 20,34 Z"), solid(0xD9FFFFFF)),
            fill(svg("M50,80 C70,66 82,52 84,38 C88,52 74,70 50,86 Z"), solid(0x33700030)),
        )
    },
    StickerArt("butterfly", "Bướm", StickerPack.Y2K) {
        val left = "M48,46 C36,14 6,8 6,30 C6,46 22,52 34,52 C18,56 14,72 24,82 C36,90 46,70 49,56 Z"
        val right = "M52,46 C64,14 94,8 94,30 C94,46 78,52 66,52 C82,56 86,72 76,82 C64,90 54,70 51,56 Z"
        listOf(
            shape(svg(left), fade(0xFF8FD3FF, 0xFF5B5BE6)),
            shape(svg(right), fade(0xFF8FD3FF, 0xFF5B5BE6)),
            fill(svg("M42,42 C34,24 16,20 15,31 C15,41 28,44 42,42 Z"), solid(0x99FFFFFF)),
            fill(svg("M58,42 C66,24 84,20 85,31 C85,41 72,44 58,42 Z"), solid(0x99FFFFFF)),
            fill(circle(28f, 70f, 6f), solid(0x99FFFFFF)),
            fill(circle(72f, 70f, 6f), solid(0x99FFFFFF)),
            shape(oval(50f, 52f, 4f, 20f), solid(0xFF2B2233)),
            line("M49,34 C46,24 40,20 36,20", 0xFF2B2233, 2.5f),
            line("M51,34 C54,24 60,20 64,20", 0xFF2B2233, 2.5f),
        )
    },
    StickerArt("disco", "Cầu disco", StickerPack.Y2K) {
        listOf(
            shape(svg("M46,4 h8 v12 h-8 Z"), solid(0xFF8F9BB8)),
            shape(circle(50f, 54f, 40f), chrome),
            line("M50,14 V94 M10,54 H90 M16,34 H84 M16,74 H84 M50,14 C24,30 24,78 50,94 M50,14 C76,30 76,78 50,94", 0x995D6B8A, 1.8f),
            fill(svg("M28,36 h12 v12 h-12 Z"), solid(0xFFFFB5D8)),
            fill(svg("M58,58 h12 v12 h-12 Z"), solid(0xFF9BE2FF)),
            fill(svg("M56,24 h9 v8 h-9 Z"), solid(0xFFFFF3A6)),
            fill(svg("M30,60 h8 v12 h-8 Z"), solid(0xE6FFFFFF)),
        )
    },
    StickerArt("planet", "Hành tinh", StickerPack.Y2K) {
        listOf(
            shape(circle(50f, 50f, 29f), fade(0xFFFFC1E3, 0xFF8E4BE0)),
            fill(svg("M24,42 C38,48 62,46 77,38 L79,46 C64,54 38,56 21,50 Z"), solid(0x55FFFFFF)),
            shape(
                svg(
                    "M74,30 C92,24 99,28 96,36 C92,50 60,68 34,73 C14,77 2,74 4,65 C6,59 14,52 23,47 " +
                        "C13,55 12,60 16,62 C26,66 78,44 86,34 C88,31 82,30 75,32 Z",
                ),
                fade(0xFFFFE77A, 0xFFFF9D2E),
            ),
        )
    },
    StickerArt("cd", "Đĩa CD", StickerPack.Y2K) {
        listOf(
            shape(circle(50f, 50f, 45f), chrome),
            fill(svg("M50,50 L92,34 A45,45 0 0,1 94,58 Z"), solid(0x88FF9BD0)),
            fill(svg("M50,50 L8,66 A45,45 0 0,1 6,42 Z"), solid(0x889BE2FF)),
            fill(svg("M50,50 L66,92 A45,45 0 0,1 46,95 Z"), solid(0x88FFF3A6)),
            fill(circle(50f, 50f, 15f), solid(0xFFEEF2FA)),
            fill(circle(50f, 50f, 7f), solid(0xFF59627A)),
        )
    },
    StickerArt("bolt", "Tia chớp", StickerPack.Y2K) {
        listOf(
            shape(svg("M60,4 L16,56 H44 L36,96 L84,40 H54 Z"), fade(0xFFFFF27A, 0xFFFFB300)),
            fill(svg("M56,14 L28,50 H36 L60,18 Z"), solid(0xCCFFFFFF)),
        )
    },
    StickerArt("smiley", "Mặt cười", StickerPack.Cute) {
        listOf(
            shape(circle(50f, 50f, 44f), fade(0xFFFFE95C, 0xFFFFC21A)),
            fill(oval(36f, 40f, 5f, 9f), solid(0xFF2B2233)),
            fill(oval(64f, 40f, 5f, 9f), solid(0xFF2B2233)),
            line("M24,58 C32,80 68,80 76,58", 0xFF2B2233, 5f),
            fill(oval(32f, 20f, 12f, 5f), solid(0x99FFFFFF)),
        )
    },
    StickerArt("daisy", "Hoa cúc", StickerPack.Cute) {
        ring(8, 29f) { x, y -> circle(x, y, 16f) }.map { shape(it, solid(0xFFFFFFFF)) } +
            ring(8, 23f) { x, y -> circle(x, y, 7f) }.map { fill(it, solid(0x22B07A3A)) } +
            listOf(
                shape(circle(50f, 50f, 17f), fade(0xFFFFDD55, 0xFFFFA62B)),
                fill(oval(45f, 44f, 6f, 4f), solid(0x99FFFFFF)),
            )
    },
    StickerArt("bow", "Nơ", StickerPack.Cute) {
        listOf(
            shape(svg("M46,54 C36,70 28,86 16,92 C22,94 34,92 38,86 C44,78 50,66 52,56 Z"), solid(0xFFE0457F)),
            shape(svg("M54,54 C64,70 72,86 84,92 C78,94 66,92 62,86 C56,78 50,66 48,56 Z"), solid(0xFFE0457F)),
            shape(svg("M50,42 C36,22 10,14 6,24 C2,38 4,58 10,64 C20,68 40,58 50,52 Z"), fade(0xFFFFA3C4, 0xFFF05A92)),
            shape(svg("M50,42 C64,22 90,14 94,24 C98,38 96,58 90,64 C80,68 60,58 50,52 Z"), fade(0xFFFFA3C4, 0xFFF05A92)),
            line("M42,44 C32,38 22,36 16,38 M58,44 C68,38 78,36 84,38", 0x88B3205A, 3f),
            shape(svg("M42,38 C46,34 54,34 58,38 C61,44 61,52 58,57 C54,61 46,61 42,57 C39,52 39,44 42,38 Z"), solid(0xFFFF7FAC)),
        )
    },
    StickerArt("cat", "Mèo", StickerPack.Cute) {
        listOf(
            shape(svg("M14,14 L38,28 H62 L86,14 C90,34 92,48 90,60 C86,82 68,92 50,92 C32,92 14,82 10,60 C8,48 10,34 14,14 Z"), fade(0xFFFFF3E0, 0xFFF3D3A8)),
            fill(svg("M19,22 L34,32 C26,36 22,40 20,46 Z"), solid(0xFFFFA9B8)),
            fill(svg("M81,22 L66,32 C74,36 78,40 80,46 Z"), solid(0xFFFFA9B8)),
            fill(svg("M44,28 H56 L52,44 H48 Z"), solid(0xFFD89A58)),
            fill(oval(33f, 56f, 5f, 7f), solid(0xFF2B2233)),
            fill(oval(67f, 56f, 5f, 7f), solid(0xFF2B2233)),
            fill(circle(35f, 53f, 1.8f), solid(0xFFFFFFFF)),
            fill(circle(69f, 53f, 1.8f), solid(0xFFFFFFFF)),
            fill(svg("M46,65 H54 L50,70 Z"), solid(0xFFE86E86)),
            line("M50,70 C48,77 42,77 40,74 M50,70 C52,77 58,77 60,74", 0xFF2B2233, 2.5f),
            fill(oval(24f, 68f, 6f, 4f), solid(0x66FF7F9C)),
            fill(oval(76f, 68f, 6f, 4f), solid(0x66FF7F9C)),
        )
    },
    StickerArt("moon", "Trăng ngủ", StickerPack.Cute) {
        listOf(
            shape(svg("M62,6 C34,8 12,28 12,54 C12,78 34,95 58,93 C72,92 84,85 90,74 C62,80 42,64 42,42 C42,26 50,14 62,6 Z"), fade(0xFFFFF0A8, 0xFFFFC24D)),
            line("M21,54 C24,58 29,58 32,54", 0xFF8A5A1C, 3f),
            fill(oval(24f, 66f, 5f, 3.5f), solid(0x88FF8C6B)),
            shape(svg("M76,20 L79,30 L89,33 L79,36 L76,46 L73,36 L63,33 L73,30 Z"), solid(0xFFFFF7D1)),
        )
    },
    StickerArt("cloud", "Mây", StickerPack.Cute) {
        listOf(
            shape(svg("M26,80 C10,80 4,68 6,58 C8,48 18,44 24,46 C22,28 38,18 52,22 C62,24 68,32 70,40 C84,36 96,46 96,60 C96,72 88,80 76,80 Z"), fade(0xFFFFFFFF, 0xFFBFE0FF)),
            fill(oval(40f, 54f, 3.4f, 5f), solid(0xFF2B2233)),
            fill(oval(62f, 54f, 3.4f, 5f), solid(0xFF2B2233)),
            line("M46,62 C49,67 53,67 56,62", 0xFF2B2233, 2.6f),
            fill(oval(32f, 63f, 5f, 3f), solid(0x88FF9CB5)),
            fill(oval(70f, 63f, 5f, 3f), solid(0x88FF9CB5)),
        )
    },
    StickerArt("fish", "Cá vàng", StickerPack.Cute) {
        listOf(
            shape(svg("M64,50 C74,34 88,26 96,28 C92,40 92,60 96,72 C88,74 74,66 64,50 Z"), fade(0xFFFFB25C, 0xFFF0561D)),
            shape(svg("M36,28 C42,14 56,12 62,16 C62,24 58,30 54,32 Z"), solid(0xFFFF8A3D)),
            shape(svg("M6,52 C14,30 36,22 54,30 C66,36 72,46 74,51 C70,62 58,74 42,76 C24,78 10,66 6,52 Z"), fade(0xFFFFCB6B, 0xFFFF7A2E)),
            line("M42,36 C36,46 36,58 42,68 M54,38 C50,46 50,58 54,66", 0x88FFFFFF, 3f),
            fill(circle(23f, 47f, 6f), solid(0xFFFFFFFF)),
            fill(circle(22f, 47f, 3.2f), solid(0xFF2B2233)),
        )
    },
    StickerArt("clover", "Cỏ bốn lá", StickerPack.Cute) {
        val leaves = listOf(
            "M50,50 C36,38 14,40 12,26 C11,14 24,10 32,18 C40,8 54,16 50,30 Z",
            "M50,50 C64,38 86,40 88,26 C89,14 76,10 68,18 C60,8 46,16 50,30 Z",
            "M50,50 C36,62 14,60 12,74 C11,86 24,90 32,82 C40,92 54,84 50,70 Z",
            "M50,50 C64,62 86,60 88,74 C89,86 76,90 68,82 C60,92 46,84 50,70 Z",
        )
        leaves.map { shape(svg(it), fade(0xFF8BE27A, 0xFF2E9E4F)) } +
            listOf(
                line("M50,50 L26,26 M50,50 L74,26 M50,50 L26,74 M50,50 L74,74", 0x77E9FFD9, 2.4f),
                line("M50,52 C52,70 56,84 64,96", 0xFF2E9E4F, 4.5f),
            )
    },
    StickerArt("strawberry", "Dâu", StickerPack.Snack) {
        listOf(
            shape(svg("M50,94 C30,88 10,58 14,38 C18,24 38,24 50,30 C62,24 82,24 86,38 C90,58 70,88 50,94 Z"), fade(0xFFFF6B7E, 0xFFD61F3C)),
            shape(svg("M50,32 C40,40 28,40 20,34 C28,30 32,26 34,20 C40,22 46,22 48,8 L54,8 C54,22 60,22 66,20 C68,26 72,30 80,34 C72,40 60,40 50,32 Z"), fade(0xFF8BE27A, 0xFF3A9E46)),
        ) + listOf(30f to 52f, 48f to 50f, 68f to 52f, 38f to 65f, 58f to 66f, 48f to 80f)
            .map { (x, y) -> fill(oval(x, y, 2f, 3.2f), solid(0xFFFFE9A8)) } +
            fill(oval(26f, 46f, 3f, 7f), solid(0x88FFFFFF))
    },
    StickerArt("cherry", "Anh đào", StickerPack.Snack) {
        listOf(
            line("M30,62 C34,38 46,20 62,10 M70,66 C72,44 68,24 62,10", 0xFF4E8F3A, 4.5f),
            shape(svg("M60,12 C70,0 90,2 96,14 C84,24 68,24 60,12 Z"), fade(0xFF9BE27A, 0xFF3A9E46)),
            shape(circle(28f, 72f, 21f), fade(0xFFFF5C74, 0xFFB80F33)),
            shape(circle(70f, 74f, 21f), fade(0xFFFF5C74, 0xFFB80F33)),
            fill(oval(21f, 64f, 5f, 7f), solid(0xAAFFFFFF)),
            fill(oval(63f, 66f, 5f, 7f), solid(0xAAFFFFFF)),
        )
    },
    StickerArt("boba", "Trà sữa", StickerPack.Snack) {
        listOf(
            shape(svg("M54,2 L62,4 L56,30 L49,28 Z"), solid(0xFFFF6FA3)),
            shape(svg("M20,26 H80 L72,92 C72,95 70,97 67,97 H33 C30,97 28,95 28,92 Z"), fade(0xFFF7DFC3, 0xFFD9A876)),
            shape(svg("M14,22 C14,18 16,16 20,16 H80 C84,16 86,18 86,22 V28 H14 Z"), fade(0xFFFFFFFF, 0xFFD6E9F5)),
            fill(svg("M24,40 H30 L35,88 H31 Z"), solid(0x77FFFFFF)),
        ) + listOf(38f to 88f, 50f to 90f, 62f to 88f, 43f to 78f, 56f to 79f, 64f to 76f, 37f to 70f)
            .map { (x, y) -> fill(circle(x, y, 5f), solid(0xFF3B2320)) }
    },
    StickerArt("mushroom", "Nấm", StickerPack.Snack) {
        listOf(
            shape(svg("M36,52 H64 C62,66 66,80 70,88 C62,96 38,96 30,88 C34,80 38,66 36,52 Z"), fade(0xFFFFF8E8, 0xFFE8D3B0)),
            shape(svg("M6,54 C6,26 28,8 50,8 C72,8 94,26 94,54 C84,62 16,62 6,54 Z"), fade(0xFFFF6B57, 0xFFC9251F)),
            fill(oval(34f, 28f, 9f, 7f), solid(0xFFFFF8E8)),
            fill(oval(64f, 24f, 6f, 5f), solid(0xFFFFF8E8)),
            fill(oval(74f, 44f, 8f, 6f), solid(0xFFFFF8E8)),
            fill(oval(48f, 46f, 6f, 5f), solid(0xFFFFF8E8)),
            fill(oval(20f, 47f, 5f, 4f), solid(0xFFFFF8E8)),
        )
    },
    StickerArt("flame", "Ngọn lửa", StickerPack.Pixel) {
        pixels(
            listOf(
                "....a.....", "...aa.....", "...aab..a.", "..aabb.aa.", ".aabbbaab.", ".abbcbbba.",
                "aabbccbbaa", "abbccccbba", "abbcddccba", "aabcddcbaa", ".aabccbaa.", "..aaaaaa..",
            ),
            mapOf('a' to 0xFFE0361B, 'b' to 0xFFFF8A1F, 'c' to 0xFFFFD23D, 'd' to 0xFFFFFBE0),
        )
    },
    StickerArt("pixelheart", "Tim pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                "..aa...aa..", ".abba.abba.", "abccbabbbba", "abcbbbbbbba", "abbbbbbbbda", "abbbbbbbbda",
                ".abbbbbbda.", "..abbbbda..", "...abbda...", "....ada....", ".....a.....",
            ),
            mapOf('a' to 0xFF3B1030, 'b' to 0xFFFF4F86, 'c' to 0xFFFFE3EC, 'd' to 0xFFC92561),
        )
    },
    StickerArt("ghost", "Ma nhỏ", StickerPack.Pixel) {
        pixels(
            listOf(
                "...aaaaa...", "..abbbbba..", ".abbbbbbba.", "abbbbbbbbba", "abbccbccbba", "abbccbccbba",
                "abbbbbbbbba", "abpbbcbbpba", "abbbbbbbbba", "abbbbbbbbba", "abbabbabbba", ".aa.aa.aaa.",
            ),
            mapOf('a' to 0xFF3E3A6B, 'b' to 0xFFF4F3FF, 'c' to 0xFF2B2233, 'p' to 0xFFFF9CB5),
        )
    },
    StickerArt("tape", "Băng cassette", StickerPack.Pixel) {
        pixels(
            listOf(
                "aaaaaaaaaaaaaa", "abbbbbbbbbbbba", "abccccccccccba", "abcddddddddcba", "abccccccccccba", "abbaaaaaaaabba",
                "abaeeabbaeeaba", "abaeeabbaeeaba", "abbaaaaaaaabba", "abbbbbbbbbbbba", "aaafffffffaaaa",
            ),
            mapOf('a' to 0xFF2B2233, 'b' to 0xFFFF6FA3, 'c' to 0xFFFFF6E3, 'd' to 0xFF5AB9C9, 'e' to 0xFFFFFFFF, 'f' to 0xFF6B5B7E),
        )
    },
) + PixelStickers + SeasonStickers

private val catalogById by lazy { StickerCatalog.associateBy { it.id } }

fun stickerArt(id: String): StickerArt = catalogById[id] ?: catalogById.getValue("sparkle")

/** Draws the art to fill the current square, optionally with the white border and shadow of a cut-out sticker. */
fun DrawScope.drawSticker(art: StickerArt, cutOut: Boolean = true) {
    val factor = size.minDimension / 100f
    scale(factor, factor, pivot = Offset.Zero) {
        if (cutOut) {
            val edges = art.layers.filter { it.edge }
            translate(1.5f, 4f) {
                edges.forEach { border(it.path, Color(0x18000000), 15f) }
                edges.forEach { border(it.path, Color(0x22000000), 11f) }
            }
            edges.forEach { border(it.path, cream, 11f) }
            edges.forEach { drawPath(it.path, cream) }
        }
        art.layers.forEach {
            if (it.line > 0f) {
                drawPath(it.path, it.brush, style = Stroke(it.line, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                drawPath(it.path, it.brush)
            }
        }
    }
}

private fun DrawScope.border(path: Path, color: Color, width: Float) =
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

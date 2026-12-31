package app.studypod.design

/** Small drawings that match the players of [PixelPresets]. */
internal val PixelStickers: List<StickerArt> = listOf(
    StickerArt("pixelstar", "Sao pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                ".....aa.....", "....abba....", "....abba....", "aaaabcbbaaaa", "abbbccbbbbba", ".abbcbbbbba.",
                "..abbbbbba..", "..abbbbbba..", ".abbbaabbda.", ".abda..adba.", ".aaa....aaa.",
            ),
            mapOf('a' to 0xFF6B3A12, 'b' to 0xFFFFC93D, 'c' to 0xFFFFF6C9, 'd' to 0xFFE8961E),
        )
    },
    StickerArt("pixelcat", "Mèo pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                ".aa......aa.", "abba....abba", "abpbaaaabpba", "abbbbbbbbbba", "abbbbbbbbbba", "abkbbbbbbkba",
                "abkbbppbbkba", "acbbbabbbbca", ".abbbbbbbba.", "..aaaaaaaa..",
            ),
            mapOf('a' to 0xFF2B2233, 'b' to 0xFFFFB765, 'p' to 0xFFFF8FA8, 'k' to 0xFF2B2233, 'c' to 0xFFFFE0B8),
        )
    },
    StickerArt("pixelfish", "Cá pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                "....aaaaa....", "a..abbwbba...", "aaabbbwbbba..", "abbbbbwbbkba.", "abbwbbwbbbbba", "abbbbbwbbbba.",
                "aaabbbwbbba..", "a..abbwbba...", "....aaaaa....",
            ),
            mapOf('a' to 0xFF7A2E12, 'b' to 0xFFFF8A2B, 'w' to 0xFFFFF6E3, 'k' to 0xFF2B2233),
        )
    },
    StickerArt("pixelflower", "Hoa pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                "...aaaa...", "..awwwwa..", "aaawwwwaaa", "awwwyywwwa", "awwyyyywwa", "awwyyyywwa",
                "awwwyywwwa", "aaawwwwaaa", "..awwwwa..", "...aaaa...",
            ),
            mapOf('a' to 0xFFB03A6B, 'w' to 0xFFFFD0E2, 'y' to 0xFFFFC93D),
        )
    },
    StickerArt("pixelrocket", "Tên lửa pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                "....aa....", "...arra...", "..arrrra..", "..awwwwa..", "..awcbwa..", "..awbbwa..", "..awwwwa..",
                ".aawwwwaa.", "arawwwwara", "arawwwwara", "aa.aaaa.aa", "...fyyf...", "....ff....",
            ),
            mapOf('a' to 0xFF2B2550, 'r' to 0xFFFF5D8F, 'w' to 0xFFF4F1FF, 'b' to 0xFF3FA7E0, 'c' to 0xFFD5F1FF, 'f' to 0xFFFF8A1F, 'y' to 0xFFFFE07A),
        )
    },
    StickerArt("pixelcloud", "Mây mưa pixel", StickerPack.Pixel) {
        pixels(
            listOf(
                "....aaaa.....", "...awwwwaa...", ".aawwwwwwwaa.", "awwwwwwwwwwwa", "awwwwwwwwwwsa", "asssssssssssa",
                ".aaaaaaaaaaa.", "..d...d...d..", ".d...d...d...", "...d...d.....",
            ),
            mapOf('a' to 0xFF33406B, 'w' to 0xFFFFFFFF, 's' to 0xFFBFD0EC, 'd' to 0xFF5AA9F0),
        )
    },
)

package app.studypod.design

/** Five round petals with a notch, used for both peach and apricot blossom. */
private fun blossom(top: Long, bottom: Long, vein: Long, heart: Long) =
    ring(5, 25f) { x, y -> circle(x, y, 20f) }.map { shape(it, fade(top, bottom)) } +
        line("M50,50 L50,24 M50,50 L75,42 M50,50 L65,71 M50,50 L35,71 M50,50 L25,42", vein, 2.6f) +
        ring(5, 15f) { x, y -> circle(x, y, 3f) }.map { fill(it, solid(heart)) } +
        fill(circle(50f, 50f, 8f), solid(heart))

/** Drawings for the seasons and holidays of [Occasion]. */
internal val SeasonStickers: List<StickerArt> = listOf(
    StickerArt("blossom", "Hoa đào", StickerPack.Season) { blossom(0xFFFFD3E0, 0xFFFF86AB, 0x99D93A72, 0xFFC92561) },
    StickerArt("apricot", "Hoa mai", StickerPack.Season) { blossom(0xFFFFEE8A, 0xFFFFC21A, 0x99D98200, 0xFFC4501B) },
    StickerArt("envelope", "Lì xì", StickerPack.Season) {
        listOf(
            shape(svg("M22,8 H78 C81,8 83,10 83,13 V89 C83,92 81,94 78,94 H22 C19,94 17,92 17,89 V13 C17,10 19,8 22,8 Z"), fade(0xFFF0384A, 0xFFB80F28)),
            fill(svg("M17,14 C30,40 70,40 83,14 V13 C83,10 81,8 78,8 H22 C19,8 17,10 17,13 Z"), solid(0xFF9C0B20)),
            line("M17,15 C30,41 70,41 83,15", 0xFFFFD75E, 3f),
            fill(circle(50f, 60f, 16f), solid(0xFFFFD75E)),
            fill(svg("M50,50 L60,60 L50,70 L40,60 Z"), solid(0xFFC8102E)),
        )
    },
    StickerArt("lantern", "Đèn ông sao", StickerPack.Season) {
        listOf(
            line("M50,2 V14 M50,82 V98 M42,86 V96 M58,86 V96", 0xFFFFB52E, 3.4f),
            shape(circle(50f, 48f, 36f), solid(0xFFFFD75E)),
            fill(circle(50f, 48f, 30f), solid(0xFFFFF3C4)),
            shape(svg("M50,10 L59,36 L86,36 L64,52 L72,78 L50,62 L28,78 L36,52 L14,36 L41,36 Z"), fade(0xFFFF5A4A, 0xFFD01530)),
            line("M50,10 V48 M86,36 L50,48 M72,78 L50,48 M28,78 L50,48 M14,36 L50,48", 0xCCFFE27A, 2.2f),
            fill(circle(50f, 48f, 6f), solid(0xFFFFE27A)),
        )
    },
    StickerArt("mooncake", "Bánh trung thu", StickerPack.Season) {
        ring(10, 33f) { x, y -> circle(x, y, 13f) }.map { shape(it, solid(0xFFC77A2C)) } +
            shape(circle(50f, 50f, 35f), fade(0xFFF2B661, 0xFFC97728)) +
            line("M50,24 a26,26 0 1,0 0.1,0 Z", 0xFF9C5518, 3f) +
            ring(4, 13f) { x, y -> circle(x, y, 8f) }.map { fill(it, solid(0xFFA9601D)) } +
            fill(circle(50f, 50f, 6f), solid(0xFFFFD98A))
    },
    StickerArt("leaf", "Lá thu", StickerPack.Season) {
        listOf(
            line("M50,70 C50,82 52,90 56,97", 0xFF8C3A14, 5f),
            shape(
                svg(
                    "M50,4 L58,22 L70,16 L68,36 L92,32 L84,46 L95,54 L74,64 L76,74 L56,71 L50,78 " +
                        "L44,71 L24,74 L26,64 L5,54 L16,46 L8,32 L32,36 L30,16 L42,22 Z",
                ),
                fade(0xFFFFB23E, 0xFFD9431A),
            ),
            line("M50,16 V72 M50,60 L28,42 M50,60 L72,42 M50,68 L30,64 M50,68 L70,64", 0x99782A0C, 2.4f),
        )
    },
    StickerArt("snowflake", "Bông tuyết", StickerPack.Season) {
        val arms = "M50,6 V94 M12,28 L88,72 M88,28 L12,72 M40,12 L50,22 L60,12 M40,88 L50,78 L60,88 " +
            "M11,42 L25,36 L23,20 M89,58 L75,64 L77,80 M89,42 L75,36 L77,20 M11,58 L25,64 L23,80"
        listOf(
            shape(circle(50f, 50f, 46f), fade(0xFF9FD2FF, 0xFF4A86D9)),
            line(arms, 0xFFFFFFFF, 5f),
        )
    },
    StickerArt("snowman", "Người tuyết", StickerPack.Season) {
        listOf(
            shape(circle(50f, 68f, 28f), fade(0xFFFFFFFF, 0xFFC4DDF5)),
            shape(circle(50f, 36f, 20f), fade(0xFFFFFFFF, 0xFFD5E8FA)),
            shape(svg("M36,2 H64 V18 H74 V24 H26 V18 H36 Z"), solid(0xFF2F3A5F)),
            fill(svg("M36,13 H64 V18 H36 Z"), solid(0xFFD7263D)),
            shape(svg("M32,48 C42,56 58,56 68,48 L70,56 C64,60 60,60 60,60 L64,78 L54,78 L52,62 C44,62 36,60 30,56 Z"), solid(0xFFD7263D)),
            fill(circle(43f, 34f, 2.6f), solid(0xFF2B2233)),
            fill(circle(57f, 34f, 2.6f), solid(0xFF2B2233)),
            fill(svg("M49,38 L66,42 L49,45 Z"), solid(0xFFFF8A2B)),
            fill(circle(44f, 74f, 2.6f), solid(0xFF2B2233)),
            fill(circle(44f, 85f, 2.6f), solid(0xFF2B2233)),
        )
    },
    StickerArt("pumpkin", "Bí ngô", StickerPack.Season) {
        listOf(
            shape(svg("M46,26 C46,16 42,10 36,8 L46,4 C54,8 57,16 56,26 Z"), solid(0xFF4E8F3A)),
            shape(oval(26f, 58f, 21f, 31f), solid(0xFFE5690F)),
            shape(oval(74f, 58f, 21f, 31f), solid(0xFFE5690F)),
            shape(oval(50f, 58f, 27f, 35f), fade(0xFFFFA63D, 0xFFF0700F)),
            fill(svg("M28,44 L42,54 L25,56 Z"), solid(0xFF33173F)),
            fill(svg("M72,44 L58,54 L75,56 Z"), solid(0xFF33173F)),
            fill(svg("M20,64 L30,69 L36,64 L44,71 L50,65 L56,71 L64,64 L70,69 L80,64 C76,82 64,86 50,86 C36,86 24,82 20,64 Z"), solid(0xFF33173F)),
        )
    },
    StickerArt("bat", "Dơi", StickerPack.Season) {
        listOf(
            shape(
                svg(
                    "M50,38 L42,24 L39,36 C30,26 14,24 3,34 C10,40 12,50 11,62 C17,56 24,56 29,62 C33,58 39,60 42,68 L50,80 " +
                        "L58,68 C61,60 67,58 71,62 C76,56 83,56 89,62 C88,50 90,40 97,34 C86,24 70,26 61,36 L58,24 Z",
                ),
                fade(0xFF8A5BC7, 0xFF40246B),
            ),
            fill(circle(45f, 46f, 3.4f), solid(0xFFFFE95C)),
            fill(circle(55f, 46f, 3.4f), solid(0xFFFFE95C)),
            fill(svg("M46,54 H54 L52,60 L50,55 L48,60 Z"), solid(0xFFFFFFFF)),
        )
    },
    StickerArt("tree", "Cây thông", StickerPack.Season) {
        listOf(
            shape(svg("M43,80 H57 V95 H43 Z"), solid(0xFF8A5A2C)),
            shape(svg("M50,42 L86,84 H14 Z"), fade(0xFF43B06A, 0xFF17693C)),
            shape(svg("M50,26 L78,62 H22 Z"), fade(0xFF54C07A, 0xFF1D7A47)),
            shape(svg("M50,12 L70,40 H30 Z"), fade(0xFF6BD08D, 0xFF2A8F56)),
            shape(svg("M50,1 L53,9 L62,9 L55,14 L58,22 L50,17 L42,22 L45,14 L38,9 L47,9 Z"), solid(0xFFFFD23D)),
        ) + listOf(Triple(44f, 34f, 0xFFFF4F5E), Triple(58f, 52f, 0xFFFFD75E), Triple(38f, 56f, 0xFF8FD3FF), Triple(64f, 74f, 0xFFFF4F5E), Triple(46f, 74f, 0xFFFFD75E), Triple(28f, 78f, 0xFFFF9CC4))
            .map { (x, y, color) -> fill(circle(x, y, 4f), solid(color)) }
    },
    StickerArt("gift", "Hộp quà", StickerPack.Season) {
        listOf(
            shape(svg("M50,28 C40,6 18,8 22,20 C25,28 40,30 50,30 C60,30 75,28 78,20 C82,8 60,6 50,28 Z"), solid(0xFFFFC93D)),
            shape(svg("M16,46 H84 V88 C84,91 82,93 79,93 H21 C18,93 16,91 16,88 Z"), fade(0xFFF0384A, 0xFFB3122C)),
            shape(svg("M10,28 H90 V48 H10 Z"), solid(0xFFE22B40)),
            fill(svg("M42,28 H58 V93 H42 Z"), solid(0xFFFFD75E)),
            fill(svg("M16,48 H84 V52 H16 Z"), solid(0x33000000)),
        )
    },
)

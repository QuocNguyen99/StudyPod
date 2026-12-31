package app.studypod.design

import app.studypod.core.dateNumber

/** The seasons and the big days of the year. Each has a player of its own, worn until the user picks another. */
enum class Occasion(val preset: SkinPreset) {
    Spring(
        SkinPreset(
            "Vườn xuân",
            Skin(
                model = PodModel.Pebble, body = 0xFFCDEBA9, bodyEnd = 0xFF8CCB7C, wheel = 0xFFFFF8FA, wheelEnd = 0xFFFFDCE7,
                button = 0xFFFF8FB3, lcd = LcdTheme.Candy, charm = "butterfly",
                stickers = listOf(
                    sticker("blossom", 0.13f, 0.93f, 1.2f, -12f), sticker("blossom", 0.89f, 0.95f, 0.8f, 20f), sticker("clover", 0.12f, 0.50f, 0.8f, -10f),
                ),
            ),
        ),
    ),
    Summer(
        SkinPreset(
            "Băng mùa hè",
            Skin(
                model = PodModel.Deck, finish = Finish.Glossy, body = 0xFFFFC23D, bodyEnd = 0xFFFF8A2B, wheel = 0xFF2C2A33,
                wheelEnd = 0xFF17161C, button = 0xFFFF5A36, lcd = LcdTheme.Night, charm = "cherry",
                stickers = listOf(sticker("daisy", 0.13f, 0.94f, 1f, 0f), sticker("flame", 0.89f, 0.94f, 0.9f, 8f)),
            ),
        ),
    ),
    Autumn(
        SkinPreset(
            "Thu lá vàng",
            Skin(
                model = PodModel.Brick, finish = Finish.Matte, body = 0xFFE0A052, bodyEnd = 0xFFB4632A, wheel = 0xFFF6E8CC,
                wheelEnd = 0xFFE0CBA2, button = 0xFF8C2F1B, lcd = LcdTheme.Moss, trim = Trim.Stitch, trimColor = 0xFFF6E8CC, charm = "leaf",
                stickers = listOf(sticker("leaf", 0.13f, 0.93f, 1.2f, -20f), sticker("mushroom", 0.88f, 0.94f, 0.9f, 10f)),
            ),
        ),
    ),
    Winter(
        SkinPreset(
            "Tuyết đầu mùa",
            Skin(
                model = PodModel.Pebble, finish = Finish.Glitter, body = 0xFFE3F0FA, bodyEnd = 0xFF9CC4E6, wheel = 0xFF4A80C4,
                wheelEnd = 0xFF274F8C, button = 0xFFFFFFFF, lcd = LcdTheme.Ice, charm = "snowflake",
                stickers = listOf(sticker("snowman", 0.14f, 0.92f, 1.3f, -6f), sticker("snowflake", 0.89f, 0.94f, 0.9f, 12f)),
            ),
        ),
    ),
    Tet(
        SkinPreset(
            "Tết đỏ",
            Skin(
                model = PodModel.Deck, body = 0xFFDB2B3C, bodyEnd = 0xFFA10F24, wheel = 0xFFFFD968, wheelEnd = 0xFFEFAE2E,
                button = 0xFFC8102E, lcd = LcdTheme.Night, trimColor = 0xFFFFD968, charm = "apricot", engraving = "chúc mừng năm mới",
                stickers = listOf(sticker("apricot", 0.13f, 0.93f, 1.2f, -10f), sticker("envelope", 0.89f, 0.93f, 1f, 12f)),
            ),
        ),
    ),
    MidAutumn(
        SkinPreset(
            "Đêm Trung thu",
            Skin(
                model = PodModel.Pebble, finish = Finish.Glitter, body = 0xFF2B3A78, bodyEnd = 0xFF111842, wheel = 0xFFFFD271, wheelEnd = 0xFFF0942B,
                button = 0xFFD7263D, lcd = LcdTheme.Night, trimColor = 0xFFFFD271, charm = "lantern",
                stickers = listOf(sticker("moon", 0.13f, 0.51f, 1f, -10f), sticker("mooncake", 0.14f, 0.93f, 1.1f, -8f), sticker("lantern", 0.88f, 0.93f, 1.1f, 10f)),
            ),
        ),
    ),
    Halloween(
        SkinPreset(
            "Đêm Halloween",
            Skin(
                model = PodModel.Brick, finish = Finish.Matte, body = 0xFF43295F, bodyEnd = 0xFF1A102B, wheel = 0xFFFF9330, wheelEnd = 0xFFDD5F0C,
                button = 0xFFA9F04A, lcd = LcdTheme.Night, trimColor = 0xFFFF9330, charm = "pumpkin",
                stickers = listOf(sticker("ghost", 0.13f, 0.93f, 1.1f, -8f), sticker("bat", 0.87f, 0.94f, 1.1f, 10f)),
            ),
        ),
    ),
    Christmas(
        SkinPreset(
            "Giáng sinh",
            Skin(
                model = PodModel.Deck, finish = Finish.Glossy, body = 0xFF23774F, bodyEnd = 0xFF0F432B, wheel = 0xFFFBF5E8, wheelEnd = 0xFFE5DAC4,
                button = 0xFFD7263D, lcd = LcdTheme.Night, trimColor = 0xFFFFE9B0, charm = "gift",
                stickers = listOf(sticker("tree", 0.13f, 0.92f, 1.3f, -6f), sticker("snowflake", 0.89f, 0.94f, 0.9f, 14f)),
            ),
        ),
    ),
    ;

    companion object {
        /** First days of the Vietnamese lunar year. After the last one the app simply shows the season. */
        private val tet = setOf(
            20260217, 20270206, 20280126, 20290213, 20300202, 20310123, 20320211, 20330131, 20340219, 20350208, 20360128, 20370215, 20380204, 20390124, 20400212,
        )

        /** Full moon of the eighth lunar month. */
        private val midAutumn = setOf(
            20260925, 20270915, 20281003, 20290922, 20300912, 20311001, 20320919, 20330908, 20340926, 20350916, 20361004, 20370924, 20380913, 20391002, 20400920,
        )

        /** [day] counts from 1970. A big day is dressed for in advance, and wins over its season. */
        fun on(day: Long): Occasion {
            fun near(dates: Set<Int>, before: Int, after: Int) = (-after..before).any { dateNumber(day + it) in dates }
            val date = dateNumber(day) % 10_000
            return when {
                near(tet, before = 14, after = 7) -> Tet
                near(midAutumn, before = 10, after = 1) -> MidAutumn
                date in 1018..1101 -> Halloween
                date in 1210..1226 -> Christmas
                // As the seasons are counted in Vietnam, where spring begins with the new year.
                date in 201..430 -> Spring
                date in 501..731 -> Summer
                date in 801..1031 -> Autumn
                else -> Winter
            }
        }
    }
}

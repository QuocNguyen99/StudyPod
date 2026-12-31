package app.studypod.design

import app.studypod.core.dateNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OccasionTest {
    @Test
    fun everyDayHasItsPlayer() {
        // Days since 1970, the date they fall on, and what the player wears.
        listOf(
            20818L to (20261231 to Occasion.Winter),
            20840L to (20270122 to Occasion.Winter),
            20841L to (20270123 to Occasion.Tet),
            20855L to (20270206 to Occasion.Tet),
            20862L to (20270213 to Occasion.Tet),
            20863L to (20270214 to Occasion.Spring),
            20938L to (20270430 to Occasion.Spring),
            20939L to (20270501 to Occasion.Summer),
            21030L to (20270731 to Occasion.Summer),
            21031L to (20270801 to Occasion.Autumn),
            21066L to (20270905 to Occasion.MidAutumn),
            21077L to (20270916 to Occasion.MidAutumn),
            21078L to (20270917 to Occasion.Autumn),
            21108L to (20271017 to Occasion.Autumn),
            21122L to (20271031 to Occasion.Halloween),
            21124L to (20271102 to Occasion.Winter),
            21176L to (20271224 to Occasion.Christmas),
            21179L to (20271227 to Occasion.Winter),
            21243L to (20280229 to Occasion.Spring),
            21195L to (20280112 to Occasion.Tet),
            25964L to (20410201 to Occasion.Spring),
        ).forEach { (day, expected) ->
            assertEquals(expected.first, dateNumber(day))
            assertEquals(expected.second, Occasion.on(day), "on ${expected.first}")
        }
        assertEquals(19700101, dateNumber(0))
        assertEquals(19691231, dateNumber(-1))
    }

    @Test
    fun everyDecorationOfAPresetExists() {
        val known = StickerCatalog.map { it.id }
        assertEquals(known.size, known.toSet().size)
        (SkinPresets + PixelPresets + Occasion.entries.map { it.preset }).forEach { preset ->
            assertTrue(known.containsAll(preset.skin.stickers.map { it.art } + listOfNotNull(preset.skin.charm)), preset.name)
        }
    }
}

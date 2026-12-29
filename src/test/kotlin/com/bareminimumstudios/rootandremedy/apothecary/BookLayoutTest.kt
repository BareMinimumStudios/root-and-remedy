package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.apothecary.BookLayout.Choice
import com.bareminimumstudios.rootandremedy.apothecary.BookLayout.Control
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class BookLayoutTest {
    @Test
    fun onlyRelevantRecipesAreVisible() {
        val paths = listOf("brew/tonic", "brew/tincture", "tea/lavender", "honey/orchid", "distill/spirit", "distill/mineral_tincture",
            "dry/sage", "grind/sage", "ingredient/crushed_seeds", "station/birch_hive", "glass/berry")
        fun pages(name: String) = paths.filter { BookLayout.shows(name, it, it == "brew/tincture") }
        assertEquals(listOf("brew/tincture", "distill/spirit", "distill/mineral_tincture"), pages("alembic"))
        assertEquals(listOf("brew/tonic", "brew/tincture"), pages("brewing_cauldron"))
        assertEquals(listOf("honey/orchid", "station/birch_hive"), pages("birch_hive"))
        for (name in listOf("wooden_hive", "mushroom_log_hive")) assertEquals(listOf("honey/orchid"), pages(name))
        for (name in listOf("iron_kettle", "copper_kettle")) assertEquals(listOf("tea/lavender"), pages(name))
        assertEquals(listOf("dry/sage"), pages("drying_rack"))
        assertEquals(listOf("grind/sage", "ingredient/crushed_seeds"), pages("mortar_and_pestle"))
        assertEquals(emptyList(), pages("unknown"))
    }

    @Test
    fun onlyPrintedTilesSelectRecipes() {
        val hits = IntArray(12)
        for (x in -6..185) for (y in -12..131) {
            val tile = BookLayout.tile(x, y)
            if (tile >= 0) hits[tile]++
            if (BookLayout.arrow(x, y) != 0) assertEquals(-1, tile)
        }
        for (i in hits.indices) {
            assertEquals(400, hits[i])
            assertEquals(i, BookLayout.tile(19 + i % 3 * 24, 22 + i / 3 * 22))
        }
        assertEquals(-1, BookLayout.tile(31, 22))
        assertEquals(-1, BookLayout.tile(19, 33))
    }

    @Test
    fun onlyExplicitFooterClicksCanPinOrSelect() {
        for (x in -6..185) for (y in -12..131) {
            val control = BookLayout.control(x, y)
            assertEquals(BookLayout.tile(x, y) >= 0, control == Control.PREVIEW)
            assertEquals(x in 106..126 && y in 103..116, control == Control.PIN)
            assertEquals(x in 128..164 && y in 103..116, control == Control.SELECT)
        }
        assertEquals(Control.DRAG, BookLayout.control(136, 20)) // output icon
        assertEquals(Control.CLOSE, BookLayout.control(161, 9))
        assertEquals(Control.SEARCH, BookLayout.control(119, 9))
        assertEquals(Control.UP, BookLayout.control(99, 110))
        assertEquals(Control.DOWN, BookLayout.control(172, 110))
        assertEquals(Control.PREVIOUS, BookLayout.control(17, 107))
        assertEquals(Control.NEXT, BookLayout.control(71, 107))
    }

    @Test
    fun cauldronSelectionRequiresAnIdleFilledStationAndValidBatch() {
        assertEquals(Choice.WATER, BookLayout.choice(false, false, false, false))
        assertEquals(Choice.READING, BookLayout.choice(true, true, false, false))
        assertEquals(Choice.BATCH, BookLayout.choice(true, false, true, false))
        assertEquals(Choice.SELECTED, BookLayout.choice(true, false, false, true))
        assertEquals(Choice.SELECT, BookLayout.choice(true, false, false, false))
    }

    @Test
    fun arrowsStayClickableOnBothSidesOfTheStation() {
        val tilt = PI / 2 - BookLayout.ANGLE
        for (camera in listOf(360.0, 700.0, 1200.0)) {
            for (sx in listOf(-225.0, 0.0, 225.0)) for (sy in listOf(-95.0, 0.0, 95.0)) {
                for ((button, direction) in listOf(17 to -1, 44 to 0, 71 to 1)) {
                    val localX = button + 0.5 - 90
                    val depth = camera - BookLayout.lift(BookLayout.ANGLE) - abs(localX) * sin(tilt)
                    val x = (sx + localX * cos(tilt)) * camera / depth
                    val y = (sy + 47.5) * camera / depth
                    val point = BookLayout.locate(x - sx, y - sy, x, y, camera)
                    assertEquals(button to 107, point)
                    assertEquals(direction, BookLayout.arrow(point.first, point.second))
                }
            }
        }
    }

    @Test
    fun bothDirectionsWrapAcrossAPartialEighthPage() {
        var index = 7
        repeat(8) {
            index = BookLayout.next(index, 87, 1)
            assertEquals((it + 1) % 8 * 12, index)
        }
        repeat(8) {
            index = BookLayout.next(index, 87, -1)
            assertEquals((7 - it) * 12, index)
        }
        assertEquals(0, BookLayout.next(0, 0, -1))
        assertEquals(0, BookLayout.next(0, 12, 1))
        assertEquals(0, BookLayout.arrow(71, 96))
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IngredientPaletteTest {
    private val petals = IntArray(64) { if (it < 40) 0xff398531.toInt() else 0xffcd2929.toInt() }

    @Test
    fun `drying keeps alpha and shade differences`() {
        assertEquals(0, IngredientPalette.dry(0))
        assertEquals(128, IngredientPalette.dry(0x80a04020.toInt()) ushr 24)
        val leaf = IngredientPalette.dry(0xff398531.toInt())
        assertTrue(((leaf ushr 8) and 255) - (leaf and 255) in 1..83)
        assertTrue(leaf != IngredientPalette.dry(0xff7cbd51.toInt()))
    }

    @Test
    fun `each grade retains the flower and foliage regardless of transparent padding`() {
        val grades = (0..2).map { grade ->
            val result = IngredientPalette.grind(petals, grade, 55)
            assertTrue(result.contentEquals(IngredientPalette.grind(petals + IntArray(512), grade, 55)))
            assertTrue(result.any { (it ushr 16 and 255) > (it ushr 8 and 255) })
            assertTrue(result.any { (it ushr 8 and 255) > (it ushr 16 and 255) })
            assertEquals(256, result.size)
            result
        }
        assertFalse(grades[0].contentEquals(grades[1]))
        assertFalse(grades[1].contentEquals(grades[2]))
    }

    @Test
    fun `a pack changing the petals changes the powder even with the same ingredient id`() {
        val blue = petals.copyOf().apply { fill(0xff3293e8.toInt(), 40) }
        assertFalse(IngredientPalette.grind(petals, 2, 18).contentEquals(IngredientPalette.grind(blue, 2, 18)))
        assertTrue(IngredientPalette.grind(IntArray(16), 2, 18).all { it == 0 })
    }
}

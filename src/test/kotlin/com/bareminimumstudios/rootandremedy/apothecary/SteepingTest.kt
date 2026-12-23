package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SteepingTest {
    @Test
    fun `bottle needs one portion and bucket needs three for every selected ingredient`() {
        for (bucket in listOf(false, true)) {
            val servings = KettleIngredients.servings(bucket)
            assertEquals(if (bucket) 3 else 1, servings)
            val filled = BooleanArray(KettleIngredients.SLOTS)
            for (column in 0..2) {
                assertEquals(null, KettleIngredients.incomplete(servings) { filled[it] })
                for (row in 0 until servings) {
                    assertEquals(row, KettleIngredients.portions(column, servings) { filled[it] })
                    filled[row * 3 + column] = true
                    val missing = if (row + 1 == servings) null else column
                    assertEquals(missing, KettleIngredients.incomplete(servings) { filled[it] })
                }
            }
            assertEquals(3 * servings, filled.count { it })
        }
    }

    @Test
    fun `an older bucket with one portion or interrupted optional extras cannot brew`() {
        val slots = mutableSetOf(0, 2)
        assertEquals(0, KettleIngredients.incomplete(3, slots::contains))
        slots.addAll(listOf(3, 6))
        assertEquals(2, KettleIngredients.incomplete(3, slots::contains))
        slots.addAll(listOf(5, 8))
        assertEquals(null, KettleIngredients.incomplete(3, slots::contains))
    }

    @Test
    fun `timer starts at brewing temperature and bitterness starts five seconds after whistle`() {
        for (degrees in 60..95) {
            val tea = Steeping(degrees, 140)
            val warmup = degrees - 20
            assertEquals(0, tea.progress(warmup))
            assertEquals(degrees, tea.temperature(warmup + 200))
            assertFalse(tea.ready(warmup + 139))
            assertTrue(tea.ready(warmup + 140))
            assertEquals(100, tea.accuracy(warmup + 140))
            assertFalse(tea.bitter(warmup + 239))
            assertTrue(tea.bitter(warmup + 240))
            assertTrue(tea.accuracy(warmup + 240) < tea.accuracy(warmup + 239))
        }
    }
}

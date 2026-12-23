package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoastTest {
    @Test
    fun `picking a tick before each crack preserves the previous roast`() {
        for ((previous, current) in Roast.entries.zipWithNext()) {
            assertEquals(previous, Roast.at(current.ticks - 1))
            assertEquals(current, Roast.at(current.ticks))
            assertEquals(current, previous.next)
        }
    }

    @Test
    fun `milk and sugar preserve roast strength and duration`() {
        val defaults = mapOf(Coffee.LIGHT to (6 to 120), Coffee.MEDIUM to (8 to 90), Coffee.DARK to (12 to 45))
        for ((profile, settings) in defaults) {
            assertEquals(settings, profile.percent to profile.seconds)
            for (drink in listOf(profile.plain, profile.milk, profile.sweet)) assertEquals(profile, Coffee.of(drink))
        }
        assertNull(Coffee.of("green_tea"))
        assertNull(Coffee.of("sweet_blend"))
    }

    @Test
    fun `existing plain and mixed coffee saves still resolve to medium`() {
        for (id in listOf("coffee", "milk_coffee", "sweet_coffee")) assertEquals(Coffee.MEDIUM, Coffee.of(id))
    }

    @Test
    fun `a ruined batch stays burnt and never produces a golden bean`() {
        assertNull(Roast.BURNT.next)
        assertEquals("burnt_coffee", Roast.at(Int.MAX_VALUE).item)
        assertEquals(0, Roast.entries.count { it.item == "golden_coffee_beans" })
    }
}

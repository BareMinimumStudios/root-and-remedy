package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PollinationTest {
    @Test
    fun `hive population responds to flowers and competition and stays bounded`() {
        assertEquals(0, Pollination.residents(0, 0))
        assertEquals(1, Pollination.residents(4, 0))
        assertEquals(2, Pollination.residents(8, 0))
        assertEquals(3, Pollination.residents(9, 0))
        assertEquals(2, Pollination.residents(9, 2))
        assertEquals(3, Pollination.residents(500, 4))
    }

    @Test
    fun `hives on the same floor spread their first surveys over 64 ticks`() {
        val delays = (-8..7).flatMap { x ->
            (-8..7).map { z -> Pollination.surveyDelay(x, 70, z) }
        }
        assertEquals((0..63).toSet(), delays.toSet())
        assertTrue(delays.groupingBy { it }.eachCount().values.all { it == 4 })
    }

    @Test
    fun `nearby plants can outvote more distant flowers`() {
        val nearby = Pollination.weight(1) * 4
        val distant = Pollination.weight(100) * 10
        assertTrue(Pollination.qualifies(nearby, nearby + distant, 60))
        assertFalse(Pollination.qualifies(distant, nearby + distant, 60))
        assertTrue(Pollination.qualifies(6.0, 10.0, 60))
        assertFalse(Pollination.qualifies(0.0, 0.0, 60))
    }

    @Test
    fun `abundance and competition are bounded`() {
        assertEquals(36000, Pollination.ticks(36000, 4, 0, 100))
        assertEquals(30000, Pollination.ticks(36000, 500, 0, 100))
        assertEquals(50400, Pollination.ticks(36000, 4, 100, 100))
        assertEquals(18000, Pollination.ticks(36000, 4, 0, 200))
    }
}

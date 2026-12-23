package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PollinationTest {
    @Test
    fun `spaced apiaries use all survey phases across chunk boundaries`() {
        for (spacing in listOf(1, 2, 4)) {
            val ticks = (0..15).flatMap { x ->
                (0..15).map { z -> Pollination.surveyDelay(32 + spacing*x, 90, 32 + spacing*z) }
            }
            assertEquals(64, ticks.distinct().size)
            assertTrue(ticks.groupingBy { it }.eachCount().values.all { it == 4 })
        }
    }

    @Test
    fun `hive population responds to flowers and competition and stays bounded`() {
        assertEquals(0, Pollination.residents(0, 0, 3))
        assertEquals(1, Pollination.residents(4, 0, 3))
        assertEquals(2, Pollination.residents(8, 0, 3))
        assertEquals(3, Pollination.residents(9, 0, 3))
        assertEquals(2, Pollination.residents(9, 2, 3))
        assertEquals(3, Pollination.residents(500, 4, 3))
    }

    @Test
    fun `flower surveys can fill colonies up to the configured capacity`() {
        assertEquals(6, Pollination.DEFAULT_CAPACITY)
        assertEquals(6, Pollination.residents(21, 0, 6))
        assertEquals(20, Pollination.residents(77, 0, 20))
        for (limit in 3..20) {
            assertEquals(limit, Pollination.residents(500, 4, limit))
            assertEquals(36000, Pollination.colonyTicks(36000, limit, limit))
            for (bees in 1..limit) {
                val duration = Pollination.colonyTicks(36001, bees, limit)
                assertTrue(duration * bees >= 36001 * limit)
                assertTrue((duration - 1) * bees < 36001 * limit)
            }
        }
    }

    @Test
    fun `two of three bees work at the same rate as four of six`() {
        assertEquals(54000, Pollination.colonyTicks(36000, 2, 3))
        assertEquals(54000, Pollination.colonyTicks(36000, 4, 6))
        assertEquals(72000, Pollination.colonyTicks(36000, 3, 6))
        assertEquals(Pollination.MAX_DURATION, Pollination.colonyTicks(12_000_000, 1, 20))
        assertFailsWith<IllegalArgumentException> { Pollination.colonyTicks(36000, 0, 6) }
        assertFailsWith<IllegalArgumentException> { Pollination.colonyTicks(36000, 4, 3) }
    }

    @Test
    fun `an abundant shared flower bed offsets row competition`() {
        assertEquals(2, Pollination.competition(21, 2, 4, 6))
        assertEquals(1, Pollination.competition(25, 2, 4, 6))
        assertEquals(0, Pollination.competition(29, 2, 4, 6))
        assertEquals(0, Pollination.competition(100, 1, 4, 6))
        assertEquals(4, Pollination.competition(4, 30, 4, 20))
        assertEquals(1, Pollination.competition(127, 1, 64, 6))
    }

    @Test
    fun `new residents speed up the rest of a batch while keeping completed work`() {
        val total = Pollination.work(36000, 6)
        val remaining = total - 12000 * 3
        assertEquals(60000, Pollination.ticksLeft(remaining, 3))
        assertEquals(30000, Pollination.ticksLeft(remaining, 6))
        assertEquals(2, Pollination.ticksLeft(7, 6))
        for (capacity in 3..20) for (bees in 1..capacity) {
            assertEquals(Pollination.colonyTicks(36001, bees, capacity),
                Pollination.ticksLeft(Pollination.work(36001, capacity), bees))
        }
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

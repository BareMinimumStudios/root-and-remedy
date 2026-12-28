package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PressureTest {
    @Test
    fun pressureAdviceTracksOnlyTheCurrentAttempt() {
        val hand = SteadyHand()
        val cue = 100L
        val x = cos(Pressure.angle(cue)) * Pressure.radius(cue, true)
        val z = sin(Pressure.angle(cue)) * Pressure.radius(cue, true)
        assertEquals("late_hold", hand.failure(cue))
        assertFalse(hand.sample(cue, cue + 1, true, x, z))
        assertEquals("early_hold", hand.failure(cue))
        assertFalse(hand.sample(cue, cue + 10, true, -x, -z))
        assertEquals("aim", hand.failure(cue))
        assertFalse(hand.sample(cue, cue + 11, true, x, z))
        assertEquals("short_hold", hand.failure(cue))
        assertEquals("late_hold", hand.failure(cue + 100))
    }

    @Test
    fun delayedAimSurvivesOneMissingSampleAtEveryRingPosition() {
        for (cue in 100L..227L) for (grinding in listOf(false, true)) {
            val radius = Pressure.radius(cue, grinding)
            val x = cos(Pressure.angle(cue)) * radius
            val z = sin(Pressure.angle(cue)) * radius
            // Up to 400 ms round trip plus 1.2 s to reach the mark, at 20 TPS.
            for (delay in listOf(2, 5, 8)) {
                val hand = SteadyHand()
                val arrival = cue + delay + 24
                assertFalse(hand.sample(cue, arrival, grinding, x, z))
                assertFalse(hand.sample(cue, arrival + 2, grinding, x + 0.02, z))
                assertTrue(hand.sample(cue, arrival + 3, grinding, x, z - 0.02))
            }
        }
    }

    @Test
    fun `extra time accepts delayed samples but never a packet burst`() {
        val cue = 40L
        val end = cue + Pressure.start(cue) + Pressure.WIDTH
        val x = cos(Pressure.angle(cue)) * Pressure.radius(cue, true)
        val z = sin(Pressure.angle(cue)) * Pressure.radius(cue, true)
        val hold = SteadyHand()
        repeat(12) { assertFalse(hold.sample(cue, end, true, x, z, 6)) }
        assertFalse(hold.sample(cue, end + 2, true, x, z, 6))
        assertTrue(hold.sample(cue, end + 3, true, x, z, 6))
        assertTrue(hold.sample(cue, end + 4, true, x, z, 6))
        assertTrue(Pressure.expired(cue, end + 6, 6))
        assertFalse(Pressure.hit(cue, end + 20, 99))
    }

    @Test
    fun `early late and absent attempts miss while the highlighted interval counts`() {
        assertFalse(Pressure.hit(-1, 7))
        for (cue in 0L..7L) {
            val start = cue + Pressure.start(cue)
            val end = start + Pressure.WIDTH
            assertFalse(Pressure.hit(cue, start - 1))
            assertTrue(Pressure.hit(cue, start))
            assertTrue(Pressure.hit(cue, end - 1))
            assertFalse(Pressure.expired(cue, end - 1))
            assertTrue(Pressure.expired(cue, end))
            assertFalse(Pressure.hit(cue, end))
            assertEquals(Pressure.WIDTH, (cue..cue + Pressure.SWEEP).count { Pressure.hit(cue, it) })
        }
    }

    @Test
    fun `holds tolerate one dropped tick but reset on a miss or longer gap`() {
        for (grinding in listOf(false, true)) for (cue in 0L..31L) {
            val hand = SteadyHand()
            val x = cos(Pressure.angle(cue)) * Pressure.radius(cue, grinding)
            val z = sin(Pressure.angle(cue)) * Pressure.radius(cue, grinding)
            val start = cue + Pressure.start(cue)
            fun sample(t: Int) = hand.sample(cue, start + t, grinding, x, z)
            assertFalse(sample(-1))
            repeat(8) { assertFalse(sample(0)) }
            assertFalse(sample(1))
            assertFalse(hand.sample(cue, start + 2, grinding, -x, -z))
            assertFalse(sample(3))
            assertFalse(sample(5))
            assertTrue(sample(6))
            assertFalse(sample(9))
            assertFalse(sample(11))
            assertTrue(sample(13))
            assertFalse(sample(Pressure.WIDTH))
        }
    }

    @Test
    fun `cooling changes during each cut and only sustained error costs quality`() {
        val cuts = Distillation(120, 240, 16)
        assertEquals(listOf(2, 4, 5, 3), (0..240).map(cuts::cooling).distinct())
        assertEquals(0, cuts.coolingLoss(24))
        assertEquals(25, cuts.coolingLoss(264))
        assertEquals(40, cuts.coolingLoss(960))
    }
}

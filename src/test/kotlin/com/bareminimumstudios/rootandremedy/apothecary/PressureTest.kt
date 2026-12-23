package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PressureTest {
    @Test
    fun `extra time accepts delayed consecutive samples but never a packet burst`() {
        val cue = 40L
        val end = cue + Pressure.start(cue) + Pressure.WIDTH
        val x = cos(Pressure.angle(cue)) * Pressure.radius(cue, true)
        val z = sin(Pressure.angle(cue)) * Pressure.radius(cue, true)
        val hold = SteadyHand()
        repeat(12) { assertFalse(hold.sample(cue, end, true, x, z, 6)) }
        assertFalse(hold.sample(cue, end + 2, true, x, z, 6))
        assertFalse(hold.sample(cue, end + 3, true, x, z, 6))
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
    fun `holding the actual target needs three consecutive ticks and resets on a miss or a gap`() {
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
            assertFalse(sample(6))
            assertTrue(sample(7))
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

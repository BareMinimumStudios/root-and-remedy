package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrewingTest {
    private val gentle = BrewStep(50, 240, 16, 30, 0)
    private val thick = BrewStep(65, 200, 10, 22, -4)

    @Test
    fun `a well timed two stage brew can reach masterwork`() {
        val batch = Brewing(1)
        batch.add(gentle, 100)
        repeat(gentle.ticks) {
            batch.tick(gentle)
            if (batch.sinceStir == gentle.interval) batch.stir(gentle)
        }
        batch.adjustFire()
        batch.add(thick, 100, gentle)
        repeat(thick.ticks) {
            batch.tick(thick)
            if (batch.sinceStir == thick.interval) batch.stir(thick)
        }
        assertEquals(Result(100, Quality.MASTERWORK), batch.finish(thick, Scoring()))
    }

    @Test
    fun `retained heat burns delicate ingredients even after lowering the flame`() {
        val batch = Brewing(2)
        batch.add(gentle, 100)
        batch.fire = 4
        repeat(145) { batch.tick(gentle) }
        val before = batch.heat
        batch.adjustFire()
        batch.tick(gentle)
        assertTrue(batch.heat > before)
        repeat(94) { batch.tick(gentle) }
        assertTrue(batch.finish(gentle, Scoring()).quality <= Quality.CRUDE)
    }

    @Test
    fun `overstirring late additions and larger batches affect independent scores`() {
        val batch = Brewing(3)
        assertTrue(batch.interval(thick) < thick.interval)
        assertTrue(batch.tolerance(thick) < thick.window)
        batch.add(gentle, 100)
        repeat(280) {
            batch.tick(gentle)
            batch.stir(gentle)
        }
        assertTrue(batch.stirring < 0)
        batch.add(thick, 100, gentle)
        assertTrue(batch.timing < 25)
        assertEquals(Quality.CRUDE, batch.ceiling)
    }
}

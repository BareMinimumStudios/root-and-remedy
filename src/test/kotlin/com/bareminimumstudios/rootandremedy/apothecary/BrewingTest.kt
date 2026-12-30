package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrewingTest {
    @Test fun preparationMistakeKeepsItsExplanationAfterALesserMistake() {
        val pot = Brewing(1)
        pot.add(gentle, 44)
        assertEquals(Quality.POOR, pot.ceiling)
        assertEquals("preparation", pot.limitReason)
        pot.cap(Quality.CRUDE, "stir")
        assertEquals("preparation", pot.limitReason)
    }

    @Test fun qualityReasonFollowsTheFirstMistakeAtTheCurrentCeiling() {
        val pot = Brewing(1)
        assertEquals("", pot.limitReason)
        pot.cap(Quality.STANDARD, "order")
        pot.cap(Quality.STANDARD, "skim")
        assertEquals("order", pot.limitReason)
        pot.add(gentle, 100)
        pot.add(gentle, 100, gentle)
        assertEquals("cold", pot.limitReason)
        assertEquals(Quality.CRUDE, pot.ceiling)
    }


    @Test fun largeBatchesCanReachHeatBeforeTheFirstHandoff() {
        for (step in listOf(BrewStep(65, 190, 22, 32, 0), BrewStep(50, 150, 22, 36, 0))) {
            val brew = Brewing(4)
            brew.add(step, 100)
            brew.fire = (step.temperature - 35) / 15
            repeat(brew.prepareAt(step)) {
                brew.tick(step, holding = brew.elapsed < brew.settle(step))
                if (brew.sinceStir == brew.interval(step)) brew.stir(step)
            }
            assertTrue(!brew.underheated(step))
        }
    }

    @Test
    fun `hand off the paddle before adding ingredients without losing stir points`() {
        val pot = Brewing(1)
        pot.add(gentle, 100)
        repeat(pot.prepareAt(gentle) - 1) {
            pot.tick(gentle)
            if (pot.sinceStir == gentle.interval) pot.stir(gentle)
        }
        val before = pot.sinceStir
        while (pot.elapsed < gentle.ticks + pot.tolerance(gentle)) pot.tick(gentle)
        assertEquals(before, pot.sinceStir)
        assertEquals(pot.samples * 100, pot.stirring)
        pot.tick(gentle)
        assertEquals(before + 1, pot.sinceStir)
    }

    @Test
    fun `bellows allow two short returns to the paddle per ingredient`() {
        val pot = Brewing(1)
        pot.add(gentle, 100)
        repeat(3) {
            pot.sinceStir = 17
            pot.resumeAfterBellows()
            assertEquals(if (it < 2) 7 else 17, pot.sinceStir)
        }
        pot.add(gentle, 100)
        assertEquals(20, pot.bellowsAllowance)
    }

    @Test
    fun `skimming never overlaps the next ingredient window`() {
        for (size in 1..4) for (grace in listOf(0, 8, 20)) for (now in 100L..107L) {
            val pot = Brewing(size)
            pot.add(gentle, 100)
            val limit = pot.prepareAt(gentle) - Pressure.start(now) - Pressure.WIDTH - grace
            repeat(limit) { pot.tick(gentle) }
            assertTrue(pot.canSkim(gentle, now, grace))
            pot.tick(gentle)
            assertTrue(!pot.canSkim(gentle, now, grace))
        }
    }

    @Test
    fun `skimming pauses only the stir timer`() {
        val pot = Brewing(1)
        pot.add(gentle, 100)
        repeat(10) { pot.tick(gentle) }
        val before = pot.sinceStir
        val elapsed = pot.elapsed
        repeat(25) { pot.tick(gentle, holding = true) }
        assertEquals(before, pot.sinceStir)
        assertEquals(elapsed + 25, pot.elapsed)
        pot.tick(gentle)
        assertEquals(before + 1, pot.sinceStir)
    }

    @Test
    fun `bellows and damper stop at the extremes and spent fuel cools even at full blast`() {
        val pot = Brewing(1)
        pot.add(gentle, 100)
        repeat(7) { pot.adjustFire() }
        assertEquals(4, pot.fire)
        repeat(200) { pot.tick(gentle) }
        assertEquals(950, pot.heat)
        repeat(260) { pot.tick(gentle, false) }
        assertEquals(200, pot.heat)
        repeat(7) { pot.adjustFire(false) }
        assertEquals(0, pot.fire)
        repeat(40) { pot.tick(gentle) }
        assertEquals(200, pot.heat)
    }

    private val gentle = BrewStep(50, 240, 16, 30, 0)
    private val thick = BrewStep(65, 200, 10, 22, -4)

    @Test
    fun `spam and cold stages cannot hide behind the other scores`() {
        fun simmer(interval: Int, fire: Int): Brewing {
            val pot = Brewing(1)
            pot.add(thick, 100)
            pot.fire = fire
            repeat(thick.ticks) {
                pot.tick(thick)
                if (pot.sinceStir == interval) pot.stir(thick)
            }
            return pot
        }
        val fast = simmer(5, 2)
        assertEquals(Quality.CRUDE, fast.finish(thick, Scoring()).quality)
        val cold = simmer(thick.interval, 1)
        assertEquals(Quality.CRUDE, cold.finish(thick, Scoring()).quality)
        cold.add(gentle, 100, thick)
        assertEquals(Quality.CRUDE, cold.ceiling)
        val onTime = simmer(thick.interval - 4, 2)
        assertEquals(Quality.MASTERWORK, onTime.ceiling)
        assertTrue(!onTime.underheated(thick))
        onTime.add(gentle, 100, thick)
        assertEquals(0, onTime.rushed)
        assertEquals(0, onTime.peakHeat)
    }

    @Test
    fun `pack authors can tighten scorching neglect and spoil limits for one stage`() {
        val delicate = gentle.copy(scorchMargin = 6, missedStirs = 1, spoilTicks = 60)
        val batch = Brewing(1)
        batch.add(delicate, 100)
        repeat(40) { batch.tick(delicate) }
        assertEquals(Quality.MASTERWORK, batch.ceiling)
        batch.tick(delicate)
        assertEquals(Quality.CRUDE, batch.ceiling)
        batch.heat = 561
        assertTrue(batch.scorched(delicate) && !batch.scorched(gentle))
        batch.elapsed = 300
        assertTrue(!batch.expired(delicate))
        batch.elapsed++
        assertTrue(batch.expired(delicate) && !batch.expired(gentle))
    }

    @Test
    fun `honey dampens small reactions to the nearest tenth in either direction`() {
        fun change(reaction: Int, stability: Int): Int {
            val batch = Brewing(1)
            batch.heat = 500
            batch.add(gentle.copy(reaction = reaction), 100, stability = stability)
            return batch.heat - 500
        }
        assertEquals(30, change(3, 0))
        assertEquals(29, change(3, 5))
        assertEquals(-29, change(-3, 5))
        assertEquals(26, change(3, 12))
        assertEquals(-114, change(-12, 5))
    }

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
        batch.adjustFire(false)
        batch.tick(gentle)
        assertTrue(batch.heat > before)
        repeat(94) { batch.tick(gentle) }
        assertTrue(batch.finish(gentle, Scoring()).quality <= Quality.CRUDE)
    }

    @Test
    fun `neglecting a stage cannot earn a refined brew from timing alone`() {
        val batch = Brewing(1)
        batch.add(gentle, 100)
        repeat(gentle.ticks) { batch.tick(gentle) }
        assertEquals(Quality.CRUDE, batch.finish(gentle, Scoring()).quality)
    }

    @Test
    fun `a cold addition can still scorch over a hot burner`() {
        val forestHoney = BrewStep(65, 180, 10, 18, -4)
        val spirit = BrewStep(50, 180, 10, 22, -8, scorchMargin = 12, missedStirs = 1)
        fun finish(coolingLead: Int): Result {
            val batch = Brewing(1)
            batch.add(forestHoney, 100)
            batch.heat = 650
            batch.flame = 650
            batch.fire = 2
            fun simmer(step: BrewStep) {
                repeat(step.ticks) {
                    batch.tick(step)
                    val cooling = step == spirit || batch.elapsed > step.ticks - coolingLead
                    if (cooling && batch.fire != 1 && batch.elapsed % 4 == 0) batch.adjustFire(false)
                    if (batch.sinceStir == step.interval) batch.stir(step)
                }
            }
            simmer(forestHoney)
            batch.add(spirit, 100, forestHoney)
            simmer(spirit)
            return batch.finish(spirit, Scoring())
        }
        assertEquals(Quality.CRUDE, finish(0).quality)
        assertEquals(Quality.MASTERWORK, finish(36).quality)
    }

    @Test
    fun `the garden antidote rewards pre-cooling before honey`() {
        fun run(preCool: Boolean): Result {
            val batch = Brewing(1)
            val onion = BrewStep(65, 240, 16, 29, -6)
            val honey = BrewStep(50, 240, 16, 28, 3)
            batch.fire = 2
            batch.flame = 650
            batch.heat = 650
            batch.add(onion, 100)
            fun stage(step: BrewStep, coolingAt: Int) {
                repeat(step.ticks) {
                    batch.tick(step)
                    if (it >= coolingAt && it % 3 == 2 && batch.fire != 1) batch.adjustFire(false)
                    if (batch.sinceStir == step.interval) batch.stir(step)
                }
            }
            stage(onion, if (preCool) 216 else 240)
            batch.add(honey, 100, onion)
            stage(honey, 0)
            return batch.finish(honey, Scoring())
        }
        assertEquals(Quality.CRUDE, run(false).quality)
        assertEquals(Quality.MASTERWORK, run(true).quality)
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

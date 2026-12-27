package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MixingTest {
    private val step = BrewStep(65, 240, 12, 30, 0)
    private val simple = Mixing.recipe("tonic", 4, 50, 0, 0, 0, 3)
    private val oil = Mixing.recipe("oil", 85, 95, 2, 2, 0, 3)

    @Test fun simpleStirringAcceptsUnevenLaps() {
        val brew = Brewing(1)
        brew.mixing = simple
        brew.add(step, 100)
        brew.fire = 2
        for (duration in listOf(12, 10, 13, 21, 34, 26, 36, 18)) {
            repeat(duration) { brew.tick(step) }
            assertTrue(brew.stir(step))
        }
        assertEquals(0, brew.strain)
        assertEquals(Quality.MASTERWORK, brew.ceiling)
        assertEquals(brew.samples * 100, brew.stirring)
    }

    @Test fun requestedRestIsNotChargedAsHesitation() {
        val brew = Brewing(1)
        val hot = step.copy(temperature = 95, interval = 16)
        brew.mixing = oil
        brew.add(hot, 100)
        brew.fire = 4
        brew.heat = 950
        brew.flame = 950
        assertEquals(0, brew.restCredit)
        repeat(16) { brew.tick(hot) }
        assertTrue(brew.stir(hot))
        brew.strain(12)
        repeat(4) {
            repeat(oil.rest(hot) + 19) { brew.tick(hot) }
            assertTrue(brew.stir(hot))
        }
        assertEquals(0, brew.strain)
        assertEquals(brew.samples * 100, brew.stirring)
        repeat(8) { brew.tick(hot) }
        brew.stir(hot)
        assertTrue(brew.strain > 0)
        brew.add(step, 100, hot)
        assertEquals(0, brew.restCredit)
    }

    @Test fun pausedPressureAndBellowsDoNotDesyncTheRestPrompt() {
        val brew = Brewing(1)
        brew.mixing = oil
        brew.add(step, 100)
        repeat(16) { brew.tick(step) }
        assertTrue(brew.stir(step))
        repeat(24) { brew.tick(step, holding = true) }
        assertEquals(oil.pulsePause, brew.remainingRest())
        repeat(oil.pulsePause) { brew.tick(step) }
        brew.resumeAfterBellows()
        assertEquals(0, brew.remainingRest())
        assertTrue(brew.stir(step))
        assertEquals(0, brew.strain)
    }

    @Test fun instructionFollowsCurrentHeatAndConfiguredRest() {
        assertEquals("pulse", oil.style(step))
        assertEquals("fold", oil.copy(viscosity = 80).style(step.copy(temperature = 50)))
        assertEquals("gentle", oil.copy(pulsePause = 0, solubility = 80).style(step))
    }

    @Test fun longestConfiguredPauseCannotCapAnOnTimeLap() {
        val delicate = step.copy(interval = 16, missedStirs = 1)
        val brew = Brewing(4)
        brew.mixing = oil.copy(pulsePause = 24)
        brew.add(delicate, 100)
        repeat(12) { brew.tick(delicate) }
        assertTrue(brew.stir(delicate))
        repeat(brew.lateAt(delicate)) { brew.tick(delicate) }
        assertEquals(Quality.MASTERWORK, brew.ceiling)
        repeat(11) { brew.tick(delicate) }
        assertEquals(Quality.CRUDE, brew.ceiling)
    }

    @Test fun propertiesAffectHandling() {
        assertEquals("gentle", simple.style)
        assertEquals("pulse", oil.style)
        assertEquals("fold", Mixing.recipe("salve", 45, 65, 1, 3, 0, 3).style)
        assertEquals(0, simple.rest(step))
        assertTrue(oil.rest(step) > 0)
        assertTrue(simple.allowance(step) > oil.allowance(step))
        assertTrue(simple.forgiveness() > oil.forgiveness())
        assertEquals(5, oil.copy(grace = 5).allowance(step) - oil.allowance(step))
    }

    @Test fun missedSkimCanBeRecoveredButIgnoringThePotCannot() {
        val brew = Brewing(1)
        brew.mixing = oil
        brew.add(step, 100)
        brew.fire = 2
        brew.strain(12)
        repeat(4) {
            repeat(28) { brew.tick(step) }
            assertTrue(brew.stir(step))
        }
        assertEquals(0, brew.strain)
        repeat(94) { brew.tick(step) }
        assertEquals(Quality.CRUDE, brew.ceiling)
    }

    @Test fun recoveryNeverRaisesACapOrGivesFreeQuality() {
        val brew = Brewing(1)
        brew.mixing = oil
        brew.cap(Quality.STANDARD)
        brew.strain(200)
        assertEquals(100, brew.strain)
        repeat(40) { brew.recover() }
        assertEquals(0, brew.strain)
        assertEquals(Quality.STANDARD, brew.ceiling)
        brew.mixing = oil.copy(recovery = 0)
        brew.strain(7)
        brew.recover()
        assertEquals(7, brew.strain)
    }
}

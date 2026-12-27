package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class InfusionTest {
    @Test fun bothMasteryAndTimingAreRequired() {
        for (tea in Infusion.entries) {
            fun grade(level: Int, delay: Int) = tea.grade(level, tea.unlock, delay, tea.ticks)
            assertEquals(Quality.STANDARD, grade(tea.unlock - 1, 0))
            assertEquals(Quality.STANDARD, grade(100, -1))
            assertEquals(Quality.STANDARD, grade(100, tea.ticks + 1))
            assertEquals(Quality.REFINED, grade(tea.unlock, 0))
            assertEquals(Quality.REFINED, grade(100, tea.ticks))
            assertEquals(Quality.SUPERIOR, grade(tea.unlock + 10, 0))
            assertEquals(Quality.MASTERWORK, grade(100, tea.ticks / 2))
            assertEquals(Quality.STANDARD, tea.grade(100, 1, 21, 20))
        }
    }

    @Test fun settlingLeavesRoomForTwoLapsAndTheNextItem() {
        for (size in 1..4) {
            val brew = Brewing(size)
            val step = BrewStep(50, 120, 22, 36, 0)
            assertTrue(brew.settle(step) + 2 * brew.interval(step) <= brew.prepareAt(step))
            assertTrue(brew.prepareAt(step) + 24 <= step.ticks - brew.tolerance(step))
        }
    }
}

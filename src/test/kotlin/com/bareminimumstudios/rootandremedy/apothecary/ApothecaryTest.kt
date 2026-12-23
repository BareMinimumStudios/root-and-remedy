package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ApothecaryTest {
    private fun uniform(score: Int) = Performance(score, score, score, score, score)

    @Test
    fun configuredPractice() {
        fun xp(repeats: Int, penalty: Int = 18) =
            Mastery.reward(45, 45, 50, Quality.STANDARD, repeats, 500, penalty, 15)
        assertTrue(xp(0) > xp(3) && xp(3) > xp(6))
        assertEquals(xp(0), xp(6, 0))
        assertEquals(0, Mastery.reward(60, 45, 50, Quality.MASTERWORK, 0, 500, 18, 15))
        assertEquals(0, Mastery.reward(100, 99, 100, Quality.MASTERWORK, 0, 500))
        assertEquals(1, Mastery.maxBatch(19, 20))
        assertEquals(2, Mastery.maxBatch(20, 20))
        assertEquals(4, Mastery.maxBatch(100, 20))
    }

    @Test
    fun `batch limits follow the current apothecary`() {
        assertEquals(listOf(1, 1, 2, 2, 3, 3, 4, 4), listOf(1, 24, 25, 49, 50, 74, 75, 100).map(Mastery::maxBatch))
    }

    @Test
    fun `default boundaries and ceilings are deterministic`() {
        val rules = Scoring()
        listOf(0, 25, 45, 60, 80, 92, 99).forEachIndexed { index, start ->
            assertEquals(Quality.entries[index], rules.evaluate(uniform(start)).quality)
            if (start > 0) assertEquals(Quality.entries[index - 1], rules.evaluate(uniform(start - 1)).quality)
        }
        assertEquals(Result(100, Quality.CRUDE), rules.evaluate(uniform(100), Quality.CRUDE))
        assertEquals(75, rules.evaluate(Performance(100, 0, 100, 100, 100)).accuracy)
    }

    @Test
    fun `per recipe weights normalize safely`() {
        val rules = Scoring(weights = listOf(1, 1, 0, 0, 0))
        assertEquals(50, rules.evaluate(Performance(-10, 200, 1, 99, 1)).accuracy)
        assertFailsWith<IllegalArgumentException> { Scoring(weights = List(5) { 0 }) }
        assertFailsWith<IllegalArgumentException> { Scoring(thresholds = listOf(5, 6, 7, 7, 80, 99)) }
    }

    @Test
    fun `instant effects have a separate upper bound`() {
        assertEquals(0, Quality.RUINED.scale(20))
        assertEquals(35, Quality.MASTERWORK.scale(20))
        assertEquals(1, Quality.POOR.scale(1))
        assertTrue(Quality.entries.all { it.instantPotency in 0.0..1.0 })
    }

    @Test
    fun `all mastery breakpoints round trip without overflow`() {
        for (level in 1..100) {
            val xp = Mastery.minimumXp(level, 25)
            assertEquals(level, Mastery.level(xp, 25))
            if (level > 1) assertEquals(level - 1, Mastery.level(xp - 1, 25))
        }
        assertEquals(1, Mastery.level(-1, 25))
        assertEquals(100, Mastery.level(Long.MAX_VALUE, 25))
    }

    @Test
    fun `failed locked and trivial recipes give no experience`() {
        fun award(level: Int, quality: Quality, repeats: Int = 0) = Mastery.reward(level, 15, 30, quality, repeats)
        assertEquals(0, award(14, Quality.MASTERWORK))
        assertEquals(0, award(15, Quality.RUINED))
        assertEquals(0, award(15, Quality.POOR))
        assertEquals(0, award(15, Quality.CRUDE))
        assertEquals(0, award(40, Quality.MASTERWORK))
        assertTrue(award(15, Quality.SUPERIOR) > award(15, Quality.STANDARD))
        assertTrue(award(15, Quality.STANDARD) > award(15, Quality.STANDARD, 10))
    }
}

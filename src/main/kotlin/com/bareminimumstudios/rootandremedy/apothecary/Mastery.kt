package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One award per completed batch. Repeating a trivial recipe cannot train a master. */
object Mastery {
    const val MAX_LEVEL = 100

    fun maxBatch(level: Int, interval: Int = 25) = (1 + level / interval).coerceIn(1, 4)

    fun level(xp: Long, step: Int): Int {
        require(step > 0)
        return 1 + sqrt(xp.coerceAtLeast(0).toDouble() / step).toInt().coerceAtMost(MAX_LEVEL - 1)
    }

    fun minimumXp(level: Int, step: Int): Long {
        require(level in 1..MAX_LEVEL && step > 0)
        return (level - 1L) * (level - 1L) * step
    }

    fun reward(level: Int, required: Int, difficulty: Int, quality: Quality, repeats: Int,
               percent: Int = 100, penalty: Int = 15, lifetime: Int = 25): Int {
        require(required in 1..MAX_LEVEL && difficulty in 1..100)
        if (level !in required until MAX_LEVEL || quality < Quality.STANDARD) return 0
        val relevance = (1.0 - (level - required) / lifetime.toDouble()).coerceAtLeast(0.0)
        if (relevance == 0.0) return 0
        val practice = 1.0 / (1.0 + repeats.coerceIn(0, 12) * penalty / 100.0)
        // Keep the first few recipes relevant while later levels cost more XP.
        val rate = if (percent <= 100) percent else 100 + (percent - 100) * level.coerceAtMost(20) / 20
        return ((5 + difficulty) * relevance * practice * quality.ordinal * rate / 400.0).roundToInt().coerceAtLeast(1)
    }
}

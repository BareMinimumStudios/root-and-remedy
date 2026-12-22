package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One award per completed batch. Repeating a trivial recipe cannot train a master. */
object Mastery {
    const val MAX_LEVEL = 100

    fun maxBatch(level: Int) = (1 + level / 25).coerceIn(1, 4)

    fun level(xp: Long, step: Int): Int {
        require(step > 0)
        return 1 + sqrt(xp.coerceAtLeast(0).toDouble() / step).toInt().coerceAtMost(MAX_LEVEL - 1)
    }

    fun minimumXp(level: Int, step: Int): Long {
        require(level in 1..MAX_LEVEL && step > 0)
        return (level - 1L) * (level - 1L) * step
    }

    fun reward(level: Int, required: Int, difficulty: Int, quality: Quality, repeats: Int): Int {
        require(required in 1..MAX_LEVEL && difficulty in 1..100)
        if (level !in required until MAX_LEVEL || quality < Quality.STANDARD) return 0
        val relevance = (1.0 - (level - required) / 25.0).coerceAtLeast(0.0)
        val practice = 1.0 / (1.0 + repeats.coerceIn(0, 12) * 0.15)
        return ((5 + difficulty) * relevance * practice * quality.ordinal / 4.0).roundToInt()
    }
}

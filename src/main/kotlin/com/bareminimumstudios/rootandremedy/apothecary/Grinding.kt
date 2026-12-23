package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Scores successive strokes around the bowl. Repeating one point never advances the grind. */
data class Grinding(val turns: Int = 0, val error: Int = 0, val sector: Int = -1, val direction: Int = 0) {
    companion object {
        fun sector(x: Double, z: Double) = ((atan2(z, x) * 4 / Math.PI).roundToInt() + 8) % 8
    }

    fun stroke(x: Double, z: Double): Grinding {
        if (!x.isFinite() || !z.isFinite() || x * x + z * z !in 0.001..0.09) return this
        val next = sector(x, z)
        val delta = (next - sector + 8) % 8
        if (sector >= 0 && delta == 0 || turns >= 64) return this
        val travel = when {
            sector < 0 || delta == 4 -> direction
            delta < 4 -> 1
            else -> -1
        }
        val distance = if (sector < 0) 2 else minOf(delta, 8 - delta)
        val reversal = if (direction != 0 && travel != direction) 18 else 0
        val miss = abs(2 - distance) * 6 + reversal
        return Grinding(turns + 1, (error + miss).coerceAtMost(100), next, travel)
    }

    fun grade(strokesPerStage: Int): Pair<Int, Int> {
        require(strokesPerStage in 2..12)
        val stage = (turns.toDouble() / strokesPerStage).roundToInt().coerceIn(1, 3)
        val deviation = abs(turns - stage * strokesPerStage)
        val loss = if (turns > 3 * strokesPerStage) 35 else 18
        return (stage - 1) to (100 - error - deviation * loss).coerceIn(0, 100)
    }
}

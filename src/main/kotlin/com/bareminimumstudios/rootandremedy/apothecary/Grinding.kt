package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Scores successive strokes around the bowl. Repeating one point never advances the grind. */
data class Grinding(val turns: Int = 0, val error: Int = 0, val sector: Int = -1) {
    fun stroke(x: Double, z: Double): Grinding {
        if (!x.isFinite() || !z.isFinite() || x * x + z * z !in 0.001..0.09) return this
        val next = ((atan2(z, x) * 4 / Math.PI).roundToInt() + 8) % 8
        val delta = abs(next - sector)
        if (delta == 0 || turns >= 64) return this
        val distance = if (sector < 0) 2 else minOf(delta, 8 - delta)
        val miss = abs(2 - distance) * 6
        return Grinding(turns + 1, (error + miss).coerceAtMost(100), next)
    }

    fun grade(strokesPerStage: Int): Pair<Int, Int> {
        require(strokesPerStage in 2..12)
        val stage = (turns.toDouble() / strokesPerStage).roundToInt().coerceIn(1, 3)
        val deviation = abs(turns - stage * strokesPerStage)
        val loss = if (turns > 3 * strokesPerStage) 35 else 18
        return (stage - 1) to (100 - error - deviation * loss).coerceIn(0, 100)
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.atan2
import kotlin.math.roundToInt

/** Scores successive strokes around the bowl. Repeating one point never advances the grind. */
data class Grinding(val turns: Int = 0, val error: Int = 0, val sector: Int = -1, val direction: Int = 0) {
    companion object {
        fun sector(x: Double, z: Double) = ((atan2(z, x) * 4 / Math.PI).roundToInt() + 8) % 8
    }

    fun quarterTurn(next: Int, travel: Int): Grinding {
        val reversal = if (direction != 0 && travel != direction) 18 else 0
        return Grinding(turns + 1, (error + reversal).coerceAtMost(100), next, travel)
    }

    fun finished(strokesPerStage: Int) = turns >= 3 * strokesPerStage

    // Keep the last completed grade while the next one is in progress.
    fun grade(strokesPerStage: Int): Pair<Int, Int> {
        require(strokesPerStage in 2..12)
        val stage = (turns / strokesPerStage).coerceIn(1, 3)
        val shortfall = (strokesPerStage - turns).coerceAtLeast(0)
        return (stage - 1) to (100 - error - shortfall * 18).coerceIn(0, 100)
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs

/** Collect the middle fraction. Both the opening and closing cuts affect purity. */
data class Distillation(val start: Int, val end: Int, val window: Int) {
    init {
        require(start in 60..1200 && end in start + 60..2400 && window in 6..30)
    }

    /** Start with modest cooling, increase it for the middle cut, then ease back near collection. */
    fun cooling(elapsed: Int) = when {
        elapsed < start / 2 -> 2
        elapsed < start + (end - start) / 3 -> 4
        elapsed < start + (end - start) * 2 / 3 -> 5
        else -> 3
    }

    fun coolingLoss(error: Int) = ((error - 24).coerceAtLeast(0) * 25 / end).coerceAtMost(40)

    fun result(opened: Int, closed: Int, source: Result, scoring: Scoring): Result {
        val early = (abs(opened - start) - window).coerceAtLeast(0)
        val late = (abs(closed - end) - window).coerceAtLeast(0)
        val accuracy = (source.accuracy - early * 2 - late * 2).coerceAtLeast(0)
        if (opened >= closed) return Result(0, Quality.RUINED)
        return scoring.evaluate(Performance(accuracy, accuracy, accuracy, accuracy, accuracy), source.quality)
    }
}

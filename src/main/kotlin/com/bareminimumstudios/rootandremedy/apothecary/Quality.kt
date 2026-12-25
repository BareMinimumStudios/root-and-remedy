package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.roundToInt

enum class Quality(val longevity: Double, val instantPotency: Double) {
    RUINED(0.0, 0.0),
    POOR(0.40, 0.35),
    CRUDE(0.65, 0.6),
    STANDARD(1.0, 0.8),
    REFINED(1.25, 0.9),
    SUPERIOR(1.5, 0.95),
    MASTERWORK(1.75, 1.0);

    // Stored effect amplifiers are zero-based. Only a masterwork reaches the configured cap.
    fun amplifier(maximum: Int): Int {
        val cap = maximum.coerceIn(1, 5)
        return when (this) {
            MASTERWORK -> cap - 1
            SUPERIOR -> (cap - 2).coerceAtLeast(0)
            REFINED -> (cap - 3).coerceAtLeast(0)
            else -> 0
        }
    }

    fun scale(base: Int): Int {
        if (this == RUINED || base <= 0) return 0
        return (base * longevity).roundToInt().coerceAtLeast(1)
    }
}

data class Performance(
    val preparation: Int,
    val heat: Int,
    val stirring: Int,
    val timing: Int,
    val finishing: Int
)

data class Result(val accuracy: Int, val quality: Quality)

data class Scoring(
    val weights: List<Int> = listOf(25, 25, 20, 20, 10),
    val thresholds: List<Int> = listOf(25, 45, 60, 80, 92, 99)
) {
    init {
        require(weights.size == 5 && weights.all { it in 0..100 } && weights.sum() > 0)
        require(thresholds.size == Quality.entries.size - 1 && thresholds.all { it in 1..100 })
        require(thresholds.zipWithNext().all { (low, high) -> low < high })
    }

    fun evaluate(scores: Performance, ceiling: Quality = Quality.MASTERWORK): Result {
        val values = listOf(scores.preparation, scores.heat, scores.stirring, scores.timing, scores.finishing)
        val accuracy = values.indices.sumOf { values[it].coerceIn(0, 100) * weights[it] } / weights.sum()
        val tier = Quality.entries[thresholds.count { accuracy >= it }]
        return Result(accuracy, minOf(tier, ceiling))
    }
}

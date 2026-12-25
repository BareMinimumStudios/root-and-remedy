package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs

/** Times are measured in loaded server ticks. Heat and flame are stored in tenths of a degree. */
data class BrewStep(
    val temperature: Int,
    val ticks: Int,
    val window: Int,
    val interval: Int,
    val reaction: Int,
    val scorchMargin: Int = 18,
    val missedStirs: Int = 2,
    val spoilTicks: Int = 1200
)

class Brewing(val size: Int) {
    init { require(size in 1..4) }

    var stage = 0
    var elapsed = 0
    var samples = 0
    var heat = 200
    var flame = 200
    var fire = 1
    var sinceStir = 0
    var rushed = 0
    var peakHeat = 0
    var preparation = 0
    var temperature = 0
    var stirring = 0
    var timing = 0
    var ceiling = Quality.MASTERWORK

    companion object {
        fun stirTicks(baseTicks: Int, size: Int) = (baseTicks - 2 * (size - 1)).coerceAtLeast(12)
    }

    fun interval(step: BrewStep) = stirTicks(step.interval, size)
    fun tolerance(step: BrewStep) = (step.window - 2 * (size - 1)).coerceAtLeast(6)
    fun scorched(step: BrewStep) = heat >= (step.temperature + step.scorchMargin) * 10
    fun expired(step: BrewStep) = elapsed > step.ticks + step.spoilTicks
    fun adjustFire(increase: Boolean = true) {
        fire = (fire + if (increase) 1 else -1).coerceIn(0, 4)
    }

    fun tick(step: BrewStep, burning: Boolean = true) {
        elapsed++
        sinceStir++
        if (sinceStir > step.missedStirs * interval(step) + 10) cap(Quality.CRUDE)
        val target = if (!burning || fire == 0) 200 else 350 + 150 * fire
        // Embers lose heat more slowly than a fresh blast builds it.
        flame += (target - flame).coerceIn(-3, 7)
        heat += (flame - heat).coerceIn(-4, 5 - size)
        if (scorched(step)) cap(Quality.CRUDE)
        if (elapsed > step.ticks + 4 * tolerance(step)) cap(Quality.POOR)
        // Warm-up and ingredient reactions get a short recovery period.
        if (elapsed <= step.ticks / 3) return
        peakHeat = maxOf(peakHeat, heat)
        samples++
        val error = (abs(heat - step.temperature * 10) / 10 - 5 + size).coerceAtLeast(0)
        temperature += (100 - 5 * error).coerceAtLeast(0)
        val late = (sinceStir - interval(step) - 5).coerceAtLeast(0)
        stirring += (100 - late * 6).coerceAtLeast(0)
    }

    fun stir(step: BrewStep): Boolean {
        if (sinceStir < 5) return false
        val early = (interval(step) - sinceStir - 5).coerceAtLeast(0)
        if (sinceStir * 2 <= interval(step) && ++rushed >= 3) cap(Quality.CRUDE)
        stirring -= early * 35
        sinceStir = 0
        return true
    }

    fun cap(quality: Quality) {
        ceiling = minOf(ceiling, quality)
    }

    // Check the whole stage so warm-up, reactions and pre-cooling are still possible.
    fun underheated(step: BrewStep) = peakHeat < (step.temperature - 10) * 10

    fun precision(step: BrewStep): Int {
        val miss = (abs(elapsed - step.ticks) - tolerance(step)).coerceAtLeast(0)
        return (100 - miss * 3).coerceAtLeast(0)
    }

    fun add(next: BrewStep, accuracy: Int, previous: BrewStep? = null, stability: Int = 0) {
        if (previous != null) {
            val score = precision(previous)
            if (score < 25 || underheated(previous)) cap(Quality.CRUDE)
            timing += score
        }
        if (accuracy < 45) cap(Quality.POOR)
        preparation += accuracy.coerceIn(0, 100)
        val shock = (abs(next.reaction) * (100 - stability) + 5) / 10
        heat = (heat + if (next.reaction < 0) -shock else shock).coerceIn(100, 1050)
        if (scorched(next)) cap(Quality.CRUDE)
        peakHeat = 0
        rushed = 0
        stage++
        elapsed = 0
        sinceStir = 0
    }

    fun finish(step: BrewStep, scoring: Scoring): Result {
        require(stage > 0)
        val score = precision(step)
        val performance = Performance(
            preparation / stage, temperature / samples.coerceAtLeast(1), stirring / samples.coerceAtLeast(1),
            if (stage == 1) 100 else timing / (stage - 1), score
        )
        return scoring.evaluate(performance, if (score == 0 || underheated(step)) minOf(ceiling, Quality.CRUDE) else ceiling)
    }
}

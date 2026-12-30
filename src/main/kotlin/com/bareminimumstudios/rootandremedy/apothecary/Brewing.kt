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

    var mixing: Mixing? = null
    var strain = 0
    var restCredit = 0
    var stage = 0

    fun strain(amount: Int) {
        strain = (strain + amount).coerceIn(0, 100)
    }

    fun recover() {
        val rate = mixing?.recovery ?: return
        strain = (strain - rate).coerceAtLeast(0)
    }

    // Pressure cues pause the same clock used to judge the next lap.
    fun remainingRest() = (restCredit - sinceStir).coerceAtLeast(0)

    fun lateAt(step: BrewStep) = interval(step) + (mixing?.allowance(step) ?: 5) + restCredit

    fun condition(step: BrewStep): Int {
        val heatError = (abs(heat / 10 - step.temperature) - 4).coerceAtLeast(0)
        val heatLoss = if (elapsed <= step.ticks / 3) 0 else heatError * 3
        return (100 - strain - heatLoss - (sinceStir - lateAt(step)).coerceAtLeast(0) * 2).coerceIn(0, 100)
    }
    var elapsed = 0
    var samples = 0
    var heat = 200
    var flame = 200
    var fire = 1
    var sinceStir = 0
    var bellowsAllowance = 20
    var rushed = 0
    var peakHeat = 0
    var preparation = 0
    var temperature = 0
    var stirring = 0
    var timing = 0
    var ceiling = Quality.MASTERWORK
    var limitReason = ""

    companion object {
        fun stirTicks(baseTicks: Int, size: Int) = (baseTicks - 2 * (size - 1)).coerceAtLeast(12)
    }

    fun interval(step: BrewStep) = stirTicks(step.interval, size)
    fun tolerance(step: BrewStep) = (step.window - 2 * (size - 1)).coerceAtLeast(6) + (mixing?.grace ?: 0)
    fun scorched(step: BrewStep) = heat >= (step.temperature + step.scorchMargin) * 10
    fun expired(step: BrewStep) = elapsed > step.ticks + step.spoilTicks
    fun adjustFire(increase: Boolean = true) {
        fire = (fire + if (increase) 1 else -1).coerceIn(0, 4)
    }

    // A real heat adjustment buys half a second to pick the paddle back up.
    // Bound this per ingredient so pumping cannot replace stirring.
    fun resumeAfterBellows() {
        val recovery = minOf(10, bellowsAllowance, (sinceStir - restCredit).coerceAtLeast(0))
        sinceStir -= recovery
        bellowsAllowance -= recovery
    }

    // Give the player the bellows first, then the paddle, then time to pick up the next item.
    fun settle(step: BrewStep) = minOf(40, step.ticks / 5, (prepareAt(step) - interval(step) * 2).coerceAtLeast(0))

    fun prepareAt(step: BrewStep) = (step.ticks - tolerance(step) - 24).coerceAtLeast(step.ticks / 2)

    fun switching(step: BrewStep) = elapsed >= prepareAt(step) ||
        elapsed + interval(step) - sinceStir >= prepareAt(step)

    fun tick(step: BrewStep, burning: Boolean = true, holding: Boolean = false) {
        elapsed++
        // Do not score a new lap against time spent switching to the requested item.
        val switching = switching(step) && elapsed <= step.ticks + tolerance(step)
        if (!holding && !switching) sinceStir++
        val profile = mixing
        // Keep the normal neglect deadline, but never cap a lap still shown as on time.
        val neglected = step.missedStirs * interval(step) + 10 + (profile?.allowance(step) ?: 0)
        if (!switching && sinceStir > maxOf(neglected, lateAt(step))) cap(Quality.CRUDE, "stir")
        val target = if (!burning || fire == 0) 200 else 350 + 150 * fire
        // Embers lose heat more slowly than a fresh blast builds it.
        flame += (target - flame).coerceIn(-3, 7)
        // Full batches must still reach the first target before the addition window.
        heat += (flame - heat).coerceIn(-4, maxOf(3, 5 - size))
        if (scorched(step)) {
            if (profile == null || heat >= (step.temperature + step.scorchMargin + 6) * 10) cap(Quality.CRUDE, "heat")
            else if (elapsed % 4 == 0) strain(2 + profile.volatility / 20)
        }
        if (elapsed > step.ticks + 4 * tolerance(step)) cap(Quality.POOR, "late")
        // Warm-up and ingredient reactions get a short recovery period.
        if (elapsed <= step.ticks / 3) return
        peakHeat = maxOf(peakHeat, heat)
        samples++
        val error = (abs(heat - step.temperature * 10) / 10 - 5 + size - (profile?.forgiveness() ?: 0)).coerceAtLeast(0)
        temperature += (100 - 5 * error).coerceAtLeast(0)
        val late = if (switching) 0 else (sinceStir - lateAt(step)).coerceAtLeast(0)
        stirring += (100 - late * 6).coerceAtLeast(0)
    }

    // Leave time to release the paddle and select the next ingredient or bottle.
    fun canSkim(step: BrewStep, now: Long, grace: Int): Boolean {
        val duration = Pressure.start(now) + Pressure.WIDTH + grace.coerceIn(0, 20)
        return elapsed + duration <= prepareAt(step)
    }

    fun stir(step: BrewStep): Boolean {
        if (sinceStir < 5) return false
        mixing?.let { profile ->
            val delay = sinceStir
            sinceStir = 0
            when {
                delay < restCredit -> strain(4 + profile.potency / 15)
                delay > lateAt(step) -> strain((delay - lateAt(step)).coerceAtMost(12))
                else -> recover()
            }
            restCredit = profile.rest(step)
            return true
        }
        val early = (interval(step) - sinceStir - 5).coerceAtLeast(0)
        if (sinceStir * 2 <= interval(step) && ++rushed >= 3) cap(Quality.CRUDE, "rushed")
        stirring -= early * 35
        sinceStir = 0
        return true
    }

    fun cap(quality: Quality, reason: String = "") {
        if (quality >= ceiling) return
        ceiling = quality
        limitReason = reason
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
            if (underheated(previous)) cap(Quality.CRUDE, "cold")
            else if (score < 25) cap(Quality.CRUDE, "timing")
            timing += score
        }
        if (accuracy < 45) cap(Quality.POOR, "preparation")
        preparation += accuracy.coerceIn(0, 100)
        val shock = (abs(next.reaction) * (100 - stability) + 5) / 10
        heat = (heat + if (next.reaction < 0) -shock else shock).coerceIn(100, 1050)
        restCredit = 0
        if (scorched(next)) cap(Quality.CRUDE, "heat")
        peakHeat = 0
        rushed = 0
        bellowsAllowance = 20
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
        val limit = if (score == 0 || underheated(step)) minOf(ceiling, Quality.CRUDE) else ceiling
        val result = scoring.evaluate(performance, limit)
        if (strain == 0) return result
        val adjusted = (result.accuracy - strain).coerceAtLeast(0)
        return scoring.evaluate(Performance(adjusted, adjusted, adjusted, adjusted, adjusted), minOf(result.quality, limit))
    }
}

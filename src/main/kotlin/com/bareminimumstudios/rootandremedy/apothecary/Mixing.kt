package com.bareminimumstudios.rootandremedy.apothecary

/** Recipe properties are independent of the player's current motion. All times are server ticks. */
data class Mixing(
    val viscosity: Int, val volatility: Int, val solubility: Int, val stability: Int,
    val potency: Int, val skimEvery: Int, val grace: Int, val recovery: Int,
    val pulseThreshold: Int = 70, val foldThreshold: Int = 65,
    val pulsePause: Int = 14, val foldPause: Int = 12,
    val dissolveGrace: Int = 11, val heatGrace: Int = 5
) {
    val style get() = when {
        volatility >= pulseThreshold -> "pulse"
        viscosity >= foldThreshold -> "fold"
        solubility < 40 -> "mix"
        else -> "gentle"
    }

    fun style(step: BrewStep) = when {
        rest(step) == 0 -> if (solubility < 40) "mix" else "gentle"
        volatility >= pulseThreshold && step.temperature >= 65 -> "pulse"
        else -> "fold"
    }

    fun rest(step: BrewStep) = when {
        volatility >= pulseThreshold && step.temperature >= 65 -> pulsePause
        viscosity >= foldThreshold -> foldPause
        else -> 0
    }

    fun allowance(step: BrewStep) = step.interval / 3 + solubility * dissolveGrace / 100 + grace
    fun forgiveness() = (stability * heatGrace / 100 + grace / 4).coerceAtMost(8)

    companion object {
        fun recipe(kind: String, difficulty: Int, hottest: Int, grind: Int, skims: Int, grace: Int, recovery: Int): Mixing {
            val viscosity = when (kind) {
                "salve", "beeswax" -> 85
                "oil", "pressed_oil" -> 65
                else -> 20
            }
            val volatility = (difficulty / 2 + (hottest - 50).coerceAtLeast(0) +
                if (kind == "oil") 10 else 0).coerceIn(0, 100)
            return Mixing(viscosity, volatility, (92 - grind * 14 - difficulty / 2).coerceIn(10, 100),
                100 - difficulty, difficulty, skims, grace, recovery)
        }
    }
}

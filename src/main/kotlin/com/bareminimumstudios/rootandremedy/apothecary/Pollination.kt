package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.sqrt

object Pollination {
    // Spread a level 8 by 8 apiary over 64 ticks, even after a chunk reload.
    fun surveyDelay(x: Int, y: Int, z: Int) = (17 * x + y + 8 * z) and 63

    fun weight(distanceSquared: Int) = 1.0 / (1 + sqrt(distanceSquared.toDouble()))

    fun qualifies(score: Double, total: Double, threshold: Int): Boolean =
        total > 0 && score > 0 && score * 100 >= total * threshold

    // Residents settle when a bloom is surveyed. This does not multiply production.
    fun residents(flowers: Int, competitors: Int): Int =
        if (flowers <= 0) 0 else (1 + (flowers - 1) / (4 + competitors.coerceIn(0, 4))).coerceAtMost(3)

    fun ticks(base: Int, flowers: Int, competitors: Int, speed: Int): Int {
        val abundance = (flowers - 4).coerceIn(0, 20)
        val competition = competitors.coerceIn(0, 4) * 10
        return (base.toLong() * (100 + competition) * 100 / (100 + abundance) / speed)
            .coerceIn(40L, 12_000_000L).toInt()
    }
}

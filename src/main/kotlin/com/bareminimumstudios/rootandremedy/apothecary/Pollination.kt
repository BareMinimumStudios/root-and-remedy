package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.sqrt

object Pollination {
    fun weight(distanceSquared: Int) = 1.0 / (1 + sqrt(distanceSquared.toDouble()))

    fun qualifies(score: Double, total: Double, threshold: Int): Boolean =
        total > 0 && score > 0 && score * 100 >= total * threshold

    fun ticks(base: Int, flowers: Int, competitors: Int, speed: Int): Int {
        val abundance = (flowers - 4).coerceIn(0, 20)
        val competition = competitors.coerceIn(0, 4) * 10
        return (base.toLong() * (100 + competition) * 100 / (100 + abundance) / speed)
            .coerceIn(40L, 12_000_000L).toInt()
    }
}

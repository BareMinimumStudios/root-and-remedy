package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.sqrt

object Pollination {
    const val MIN_CAPACITY = 3
    const val DEFAULT_CAPACITY = 6
    const val MAX_CAPACITY = 20
    const val MAX_DURATION = 12_000_000 * MAX_CAPACITY

    // Fold tile coordinates into the low bits so rows spaced 2 or 4 blocks
    // apart still use all 64 phases. Keep the same phase across reloads.
    fun surveyDelay(x: Int, y: Int, z: Int): Int {
        fun fold(value: Int) = (value and 7) xor ((value shr 3) and 3) xor ((value shr 5) and 7)
        val a = fold(x)
        val b = fold(z)
        return (17 * a + 8 * b + y) and 63
    }

    fun weight(distanceSquared: Int) = 1.0 / (1 + sqrt(distanceSquared.toDouble()))

    fun qualifies(score: Double, total: Double, threshold: Int): Boolean =
        total > 0 && score > 0 && score * 100 >= total * threshold

    // A shared flower bed can offset crowding. Each extra hive needs another patch.
    fun competition(flowers: Int, neighbours: Int, minimum: Int, capacity: Int): Int {
        val fullPatch = maxOf(minimum, 1 + (capacity - 1) * 4)
        val extraPatches = (flowers - fullPatch).coerceAtLeast(0) / maxOf(minimum, 4)
        return (neighbours - extraPatches).coerceIn(0, 4)
    }

    fun residents(flowers: Int, competitors: Int, capacity: Int): Int =
        if (flowers <= 0) 0 else (1 + (flowers - 1) / (4 + competitors.coerceIn(0, 4))).coerceAtMost(capacity)

    // A colony at 2/3 capacity works at 2/3 speed. Round up, never finishing early.
    fun colonyTicks(fullTicks: Int, bees: Int, capacity: Int): Int {
        require(capacity in MIN_CAPACITY..MAX_CAPACITY && bees in 1..capacity)
        return ((fullTicks.toLong() * capacity + bees - 1) / bees).toInt()
    }

    // Work is measured in bee-ticks, so arrivals can change speed without restarting a batch.
    fun work(fullTicks: Int, capacity: Int) = colonyTicks(fullTicks, 1, capacity)

    fun ticksLeft(work: Int, bees: Int) = if (bees <= 0) 0 else (work + bees - 1) / bees

    fun ticks(base: Int, flowers: Int, competitors: Int, speed: Int): Int {
        val abundance = (flowers - 4).coerceIn(0, 20)
        val competition = competitors.coerceIn(0, 4) * 10
        return (base.toLong() * (100 + competition) * 100 / (100 + abundance) / speed)
            .coerceIn(40L, 12_000_000L).toInt()
    }
}

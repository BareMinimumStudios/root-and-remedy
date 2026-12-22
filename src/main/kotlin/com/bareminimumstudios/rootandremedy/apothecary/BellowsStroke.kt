package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs

/** A stroke starts at rest. Crossing the middle rearms the handle for another stroke. */
class BellowsStroke {
    private var readyAt = Long.MAX_VALUE

    fun sample(tick: Long, position: Int): Int {
        if (abs(position) <= 20) {
            readyAt = tick
            return 0
        }
        if (tick <= readyAt || tick - readyAt > 30 || abs(position) !in 76..100) return 0
        readyAt = Long.MAX_VALUE
        return if (position > 0) 1 else -1
    }

    fun release() {
        readyAt = Long.MAX_VALUE
    }
}

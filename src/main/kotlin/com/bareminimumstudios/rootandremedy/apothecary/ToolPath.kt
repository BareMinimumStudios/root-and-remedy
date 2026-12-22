package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

/** Integrate short, signed arcs. Crossing north, reversing and starting a new drag are distinct. */
class ToolPath {
    private var last = -100L
    private var x = 0.0
    private var z = 0.0
    private var travel = 0.0

    fun reset() {
        last = -100L
        travel = 0.0
    }

    fun sample(now: Long, u: Double, v: Double, start: Boolean, grinding: Boolean): Boolean {
        if (now <= last) return false
        val radius = u * u + v * v
        if (radius !in (if (grinding) 0.003..0.096 else 0.009..0.115)) {
            reset()
            return false
        }
        val elapsed = now - last
        val step = atan2(x * v - z * u, x * u + z * v)
        last = now
        x = u
        z = v
        if (start || elapsed > 7 || abs(step) > minOf(1.45, elapsed * 1.1)) {
            travel = 0.0
            return false
        }
        travel += step
        val goal = if (grinding) PI / 2 else PI * 2
        if (abs(travel) + 0.045 < goal) return false
        travel -= if (travel > 0) goal else -goal
        return true
    }
}

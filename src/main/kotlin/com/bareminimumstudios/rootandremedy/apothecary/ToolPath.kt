package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

/** Integrate short, signed arcs. Crossing north, reversing and starting a new drag are distinct. */
class ToolPath {
    private var last = -100L
    private var x = 0.0
    private var z = 0.0
    private var travel = 0.0

    private var anchor = -1

    fun reset() {
        anchor = -1
        last = -100L
        travel = 0.0
    }

    // Keep following the hand through a pressure prompt. Resume from the last position
    // without charging for motion during the prompt or losing the player's direction.
    fun grind(state: Grinding, now: Long, lastStroke: Long, u: Double, v: Double, start: Boolean, pressing: Boolean): Grinding {
        if (now <= last) return state
        if (pressing) {
            sample(now, u, v, true, true)
            if (last == now) anchor = Grinding.sector(u, v)
            return state
        }
        if (!sample(now, u, v, start, true, now - lastStroke >= 3)) return state
        val base = if (anchor < 0) state else state.copy(sector = anchor)
        anchor = -1
        val scale = 0.2 / hypot(u, v)
        val next = base.stroke(u * scale, v * scale)
        return if (next.turns == state.turns) state else next
    }

    fun stir(now: Long, u: Double, v: Double, start: Boolean, pressing: Boolean): Boolean =
        sample(now, u, v, start || pressing, grinding = false)

    fun sample(now: Long, u: Double, v: Double, start: Boolean, grinding: Boolean, ready: Boolean = true): Boolean {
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
            if (grinding && anchor >= 0) anchor = Grinding.sector(u, v)
            return false
        }
        travel += step
        val goal = if (grinding) PI / 2 else PI * 2
        if (!ready) {
            travel = travel.coerceIn(-goal, goal)
            return false
        }
        if (abs(travel) + 0.045 < goal) return false
        travel -= if (travel > 0) goal else -goal
        return true
    }
}

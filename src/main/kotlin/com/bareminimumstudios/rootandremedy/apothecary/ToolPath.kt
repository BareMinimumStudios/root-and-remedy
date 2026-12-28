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

    private var completedDirection = 0
    var jumped = false
        private set

    fun reset() {
        jumped = false
        completedDirection = 0
        last = -100L
        travel = 0.0
    }

    // Keep following the hand through a pressure prompt. Resume from the last position
    // without charging for motion during the prompt or losing the player's direction.
    fun grind(state: Grinding, now: Long, lastStroke: Long, u: Double, v: Double, start: Boolean, pressing: Boolean): Grinding {
        if (now <= last) return state
        if (pressing) {
            sample(now, u, v, true, true)
            return state
        }
        if (!sample(now, u, v, start, true, now - lastStroke >= 3)) return state
        // The integrated arc already measures the quarter turn. Its endpoint can be
        // anywhere after dragging to a target, lifting the tool or crossing the seam.
        return state.quarterTurn(Grinding.sector(u, v), completedDirection)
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
        jumped = !start && elapsed <= 7 && abs(step) > minOf(1.45, elapsed * 1.1)
        if (start || elapsed > 7 || jumped) {
            travel = 0.0
            return false
        }
        travel += step
        val goal = if (grinding) PI / 2 else PI * 2
        if (!ready) {
            travel = travel.coerceIn(-goal, goal)
            return false
        }
        if (abs(travel) + 0.045 < goal) return false
        completedDirection = if (travel > 0) 1 else -1
        travel -= completedDirection * goal
        return true
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Shared by the server and the moving ring on the workstation. All times are server ticks. */
object Pressure {
    const val SWEEP = 46
    const val WIDTH = 32

    fun lapTicks(interval: Int, aiming: Boolean) = if (aiming || interval <= 0) 16 else interval.coerceAtLeast(12)

    fun angle(cue: Long) = ((cue xor (cue shr 4)) and 7) * PI / 4
    fun radius(cue: Long, grinding: Boolean) =
        (if (grinding) 0.155 else 0.225) * (if (cue and 8L == 0L) 1.0 else 0.65)

    fun tolerance(grinding: Boolean) = if (grinding) 0.085 else 0.105

    fun inside(cue: Long, grinding: Boolean, x: Double, z: Double): Boolean {
        val r = radius(cue, grinding)
        val dx = x - cos(angle(cue)) * r
        val dz = z - sin(angle(cue)) * r
        val tolerance = tolerance(grinding)
        return dx * dx + dz * dz <= tolerance * tolerance
    }

    fun start(cue: Long) = 5 + (cue % 4).toInt()
    fun hit(cue: Long, now: Long, grace: Int = 0) = cue >= 0 && now - cue in start(cue) until start(cue) + WIDTH + grace.coerceIn(0, 20)
    fun expired(cue: Long, now: Long, grace: Int = 0) = cue >= 0 && now - cue >= start(cue) + WIDTH + grace.coerceIn(0, 20)
}


/** Three distinct samples in the target, at most two ticks apart. A burst of input packets cannot finish a hold. */
class SteadyHand {
    private var last = -1L
    private var samples = 0
    private var current = -1L
    private var attempted = -1L
    private var reason = "late_hold"

    fun failure(cue: Long) = if (attempted == cue) reason else "late_hold"

    fun sample(cue: Long, now: Long, grinding: Boolean, x: Double, z: Double, grace: Int = 0): Boolean {
        if (now <= last || cue < 0) return false
        if (attempted != cue) {
            attempted = cue
            reason = "late_hold"
        }
        if (Pressure.expired(cue, now, grace)) return false
        val inside = Pressure.inside(cue, grinding, x, z)
        if (!Pressure.hit(cue, now, grace)) {
            if (inside) reason = "early_hold"
            return false
        }
        if (inside) reason = "short_hold" else if (reason != "short_hold") reason = "aim"
        // Allow a delayed packet, but never award a missing or duplicate sample.
        if (current != cue || now - last > 2) samples = 0
        current = cue
        last = now
        if (!inside) {
            samples = 0
            return false
        }
        return ++samples >= 3
    }
}

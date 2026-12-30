package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object StationMotion {
    fun ease(progress: Double): Double {
        val t = progress.coerceIn(0.0, 1.0)
        return t * t * (3 - 2 * t)
    }

    // Intersect the cursor ray with the hanging stems, 0.053 blocks in front of the rack.
    fun rackOffset(x: Double, y: Double, distance: Double, pitch: Double): Double {
        val forward = cos(pitch)
        return x * (distance * forward - 0.053) / (forward - y * sin(pitch)).coerceAtLeast(0.001)
    }

    fun rackHook(offset: Double) = ((offset + 0.5) * 4).toInt().coerceIn(0, 3)

    // The server counts loaded ticks. Interpolate only from the latest rack snapshot.
    fun drying(total: Int, remaining: Int, elapsed: Long, partial: Float): Float {
        if (remaining <= 0) return 1f
        if (total <= 0) return 0f
        val left = remaining - elapsed.coerceIn(0, remaining.toLong()) - partial.coerceIn(0f, 1f)
        return (1f - left / total).coerceIn(0f, 1f)
    }

    // Each accepted stroke contributes one turn. Overlapping strokes add momentum.
    fun turn(age: Double): Double = (ease(age / 12.0) - 1.0) * 2 * PI

    fun sweep(from: Int, to: Int, progress: Double): Double {
        val delta = (to - from + 12) % 8 - 4
        return (to - delta * (1.0 - ease(progress))) * PI / 4
    }

    fun kettleShot(roast: Double, pitcher: Double, pour: Double, steady: Boolean): String? = when {
        steady -> "pitcher"
        roast > 0.1 -> "roast"
        pitcher > 0.1 && pour > 0.1 -> "decant"
        pitcher > 0.1 -> "pitcher"
        pour > 0.1 -> "pour"
        else -> null
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.exp

object StationMotion {
    fun ease(progress: Double): Double {
        val t = progress.coerceIn(0.0, 1.0)
        return t * t * (3 - 2 * t)
    }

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
}

/** Critically damped lens. Retain velocity when the player turns away halfway through a move. */
class FocusMotion {
    var depth = 0.0
        private set
    private var velocity = 0.0

    fun advance(target: Double, seconds: Double): Double {
        val speed = if (target > depth) 14.0 else 12.0
        val offset = depth - target
        val slope = velocity + speed * offset
        val decay = exp(-speed * seconds)
        depth = target + (offset + slope * seconds) * decay
        velocity = (velocity - slope * speed * seconds) * decay
        if (target == 0.0 && depth < 0.0001) reset()
        return depth
    }

    fun reset() {
        depth = 0.0
        velocity = 0.0
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.atan

/** Coordinates in model pixels, measured from the front-facing table block. */
class TablePour(age: Float, remaining: Int) {
    private fun ease(value: Float) = StationMotion.ease(value.toDouble()).toFloat()

    // Lift before sliding the glass under the lip, and keep the pitcher clear until it slides out.
    private val lift = ease(age / 5) * (1 - ease((age - 21) / 5))
    private val arrive = ease((age - 4) / 3) * (1 - ease((age - 18) / 3))
    val tilt = ease((age - 3) / 4) * (1 - ease((age - 17) / 5))
    val flow = age - 7f
    val portions = remaining + 1 - ease(flow / DURATION)
    val fill = ease((flow - FLIGHT) / DURATION)
    // A full pitcher needs only a slight tip. Below half full the cross section becomes triangular.
    private val depth = PORTION_HEIGHT * portions
    private val slope = if (depth > DEPTH / 2) (DEPTH - depth) / INNER_RADIUS
        else DEPTH * DEPTH / (4 * INNER_RADIUS * depth.coerceAtLeast(0.01f))
    val angle = minOf(76f, atan(slope) * (180f / PI.toFloat())) * tilt
    val lipX = 8f + (SPOUT - 8f) * SCALE + 1.6f * lift
    val lipY = HEIGHT * SCALE + 2f * lift
    val potX = 3f + 1.6f * lift
    val potY = 5f + 3.5f * lift
    val cupZ = 9.75f + 5f * (1 - arrive)
    val cupY = 1.6f * (1 - arrive)

    companion object {
        const val SCALE = 0.75f
        const val HEIGHT = 12f
        const val SPOUT = 2.75f
        const val PORTION_HEIGHT = 3.38f
        const val INNER_RADIUS = 3.6f
        private const val DEPTH = HEIGHT - 1.04f
        const val TICKS = 26L
        const val CUP_X = 3.8f
        const val PAIR_OFFSET = 3.28f
        const val SET_FORWARD = 3.8f
        const val DURATION = 8f
        const val FLIGHT = 2.5f
    }
}

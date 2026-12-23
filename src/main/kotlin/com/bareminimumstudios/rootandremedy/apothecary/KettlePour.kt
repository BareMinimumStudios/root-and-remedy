package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI

/** Kettle and receiving vessel share one path, in model pixels. */
class KettlePour(age: Double, hand: Float, pitcher: Boolean, preview: Double = 0.0) {
    private fun ease(value: Double) = StationMotion.ease(value).toFloat()

    val lift = maxOf(hand, ease(age / 7) * (1 - ease((age - 23) / 9)))
    private val tilt = maxOf(hand * 0.46f, ease((age - 4) / 6) * (1 - ease((age - 21) / 6)))
    val angle = (36f * tilt - 4f * lift) * PI.toFloat() / 180f

    // Pivot at the outer edge of the spout so the stream stays attached during rotation.
    val lipX = SPOUT_X + (if (pitcher) 2.46f else 2.05f) * lift
    val lipY = SPOUT_Y + (if (pitcher) TablePour.HEIGHT + 4.3f - SPOUT_Y else 1.65f) * lift

    // Bring the pitcher in from the player's side. A slow drag can park it beside the
    // kettle, but it only moves under the nozzle when the kettle has lifted clear.
    private val approach = if (age in 0.0..32.0) maxOf(preview, age / TRAVEL_TICKS) else preview
    private val depart = if (age in 0.0..32.0) ease((age - 23) / TRAVEL_TICKS) else 0f
    val travel = ease(approach) * (1f - depart)
    private val slide = if (pitcher) ease((lift - 0.46) / 0.54) * travel else lift
    val targetX = if (pitcher) -5.6f + 4f * slide else 1.28f
    val targetZ = if (pitcher) 12.5f - 1.25f * slide + 22f * (1 - travel) else 16f - 8f * slide

    companion object {
        const val TRAVEL_TICKS = 9.0
        const val SPOUT_BASE_X = 3.1875f
        // Low outside corner of the 22.5 degree lip, relative to the spout base.
        const val SPOUT_X = SPOUT_BASE_X - 3.108f
        const val SPOUT_Y = 7.584f
    }
}

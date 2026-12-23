package com.bareminimumstudios.rootandremedy.client

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The grip and its hit target share the board's pivot in model pixels. */
internal object BellowsMount {
    const val X = 11.1f
    const val Z = 18.95f
    const val SCALE = 0.36f
    // The three feet are 6.35 model pixels below the pivot.
    const val Y = 6.35f * SCALE
    const val YAW = -32f
    const val HINGE = -3.8f

    fun angle(stroke: Float) = 17f - stroke * 13f

    fun grip(stroke: Float, project: (Double, Double, Double) -> Pair<Double, Double>): Pair<Double, Double> {
        val tilt = angle(stroke) * PI / 180
        val yaw = YAW * PI / 180
        val arm = 14.1 - HINGE
        val reach = (HINGE + arm * cos(tilt) - 0.55 * sin(tilt)) * SCALE
        val height = (0.18 + arm * sin(tilt) + 0.55 * cos(tilt)) * SCALE
        return project(X + reach * cos(yaw), Y + height, Z - reach * sin(yaw))
    }
}

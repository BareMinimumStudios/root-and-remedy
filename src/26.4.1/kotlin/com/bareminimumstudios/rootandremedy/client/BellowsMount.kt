package com.bareminimumstudios.rootandremedy.client

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The grip and its hit target share the board's pivot in model pixels. */
internal object BellowsMount {
    const val X = 10.5f
    const val Z = 18.95f
    const val SCALE = 0.36f
    // The three feet are 8.69876 model pixels below the pivot.
    const val Y = 8.69876f * SCALE
    const val YAW = -32f

    fun angle(stroke: Float) = 16.1f - stroke.coerceIn(-1f, 1f) * 7.75f

    fun grip(stroke: Float, project: (Double, Double, Double) -> Pair<Double, Double>): Pair<Double, Double> {
        val tilt = angle(stroke) * PI / 180
        val yaw = YAW * PI / 180
        val arm = 14.1
        val reach = (arm * cos(tilt) - 0.55 * sin(tilt)) * SCALE
        val height = (arm * sin(tilt) + 0.55 * cos(tilt)) * SCALE
        return project(X + reach * cos(yaw), Y + height, Z - reach * sin(yaw))
    }
}

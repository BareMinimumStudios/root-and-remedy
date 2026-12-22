package com.bareminimumstudios.rootandremedy.client

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The grip and its hit target share the board's pivot in model pixels. */
internal object BellowsMount {
    const val X = 14.25f
    const val Y = 2.286f
    const val Z = 19.1f
    const val SCALE = 0.36f
    const val YAW = -27f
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

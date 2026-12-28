package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

object BookLayout {
    const val ANGLE = 1.4625f
    const val TURN_NS = 360_000_000L
    fun lift(angle: Float) = (sin(angle) + 0.09f) * 15f

    // Intersect the camera ray with the folded paper, including the offset of the
    // spine from screen centre. Local coordinates use the top left of the spread.
    fun locate(px: Double, py: Double, dx: Double, dy: Double, distance: Double): Pair<Int, Int> {
        val tilt = Math.PI / 2 - ANGLE
        val z = lift(ANGLE)
        val x = px - dx * z / distance
        val side = if (x < 0) -1 else 1
        val u = x / (1 + side * dx * tan(tilt) / distance)
        val v = py - dy * (z + abs(u) * tan(tilt)) / distance
        return floor(90 + u / cos(tilt)).toInt() to floor(60 + v).toInt()
    }

    fun shows(station: String, path: String, distillable: Boolean): Boolean = when (station) {
        "brewing_cauldron" -> path.startsWith("brew/")
        "iron_kettle", "copper_kettle" -> path.startsWith("tea/")
        "wooden_hive", "birch_hive", "mushroom_log_hive" ->
            path == "station/$station" || path.startsWith("honey/")
        "alembic" -> path == "station/alembic" || path.startsWith("distill/") ||
            (distillable && path.startsWith("brew/"))
        "mortar_and_pestle" -> path == "station/$station" || path.startsWith("ingredient/") || path.startsWith("grind/")
        "drying_rack" -> path == "station/$station" || path.startsWith("dry/")
        else -> false
    }

    // The printed tiles are 20 by 20, with four pixels between columns and two between rows.
    fun tile(x: Int, y: Int): Int {
        val dx = x - 9
        val dy = y - 12
        if (dx !in 0..67 || dy !in 0..85 || dx % 24 >= 20 || dy % 22 >= 20) return -1
        return dy / 22 * 3 + dx / 24
    }

    fun arrow(x: Int, y: Int) = when {
        y !in 98..118 -> 0
        x in 5..30 -> -1
        x in 58..84 -> 1
        else -> 0
    }

    fun next(index: Int, size: Int, delta: Int): Int {
        val count = ((size + 11) / 12).coerceAtLeast(1)
        return Math.floorMod(index / 12 + delta, count) * 12
    }
}

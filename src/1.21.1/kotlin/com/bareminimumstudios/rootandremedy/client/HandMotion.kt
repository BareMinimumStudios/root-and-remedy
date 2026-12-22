package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.StationInventory
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.hypot
import net.minecraft.client.Minecraft

/** Local visual response is independent of server round trips. Only the server awards strokes. */
class HandMotion {
    var x = 0.14
        private set
    var z = -0.15
        private set
    var turn = 0.0
        private set
    var speed = 0.0
        private set
    var dragging = false
    var targetX = x
        private set
    var targetZ = z
        private set

    fun aim(u: Double, v: Double, radius: Double) {
        val scale = radius / hypot(u, v).coerceAtLeast(radius)
        targetX = u * scale
        targetZ = v * scale
    }

    fun advance(dt: Double) {
        val oldX = x
        val oldZ = z
        val follow = 1 - exp(-dt * 26)
        x += (targetX - x) * follow
        z += (targetZ - z) * follow
        val arc = atan2(oldX * z - oldZ * x, oldX * x + oldZ * z)
        turn += arc
        val velocity = (hypot(x - oldX, z - oldZ) / dt.coerceAtLeast(0.001)).coerceAtMost(1.0)
        speed += (velocity - speed) * (1 - exp(-dt * 10))
    }

    companion object {
        fun of(station: StationInventory): HandMotion? {
            val focus = Minecraft.getInstance().screen as? StationFocus ?: return null
            return if (focus.station === station) focus.hand else null
        }
    }
}

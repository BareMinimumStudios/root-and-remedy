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
    var lagX = 0.0
        private set
    var lagZ = 0.0
        private set
    var grip = 0.0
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

    fun advance(dt: Double, grinding: Boolean) {
        val oldX = x
        val oldZ = z
        val follow = when {
            !dragging -> 1 - exp(-dt * 16)
            grinding -> 1.0
            else -> 1 - exp(-dt * 36)
        }
        x += (targetX - x) * follow
        z += (targetZ - z) * follow
        // Let the grip trail the tip through direction changes and settle as the player lets go.
        val damping = exp(-dt * 12)
        lagX = (lagX + oldX - x) * damping
        lagZ = (lagZ + oldZ - z) * damping
        grip += ((if (dragging) 1.0 else 0.0) - grip) * (1 - damping)
        val arc = atan2(oldX * z - oldZ * x, oldX * x + oldZ * z)
        if (hypot(x, z) > 0.025 && hypot(oldX, oldZ) > 0.025) turn += arc
        val velocity = (hypot(x - oldX, z - oldZ) / dt.coerceAtLeast(0.001)).coerceAtMost(1.0)
        speed += (velocity - speed) * (1 - exp(-dt * 10))
    }

    companion object {
        fun of(station: StationInventory): HandMotion? {
            val focus = Minecraft.getInstance().gui.screen() as? StationFocus ?: return null
            return if (focus.station === station) focus.hand else null
        }
    }
}

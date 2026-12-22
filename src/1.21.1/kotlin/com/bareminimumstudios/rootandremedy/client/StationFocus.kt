package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.FocusMotion
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.bareminimumstudios.rootandremedy.station.Workstation
import kotlin.math.sqrt
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

object StationFocus {
    private val lens = FocusMotion()
    private var previous = 0L
    private var session = -1

    fun project(fov: Double): Double {
        val game = Minecraft.getInstance()
        val player = game.player
        val level = game.level
        val now = System.nanoTime()
        val seconds = (now - previous) * 1e-9
        previous = now
        if (player == null || level == null || player !== game.cameraEntity || !player.isAlive ||
            player.isSpectator || player.isScoping || !game.options.cameraType.isFirstPerson) {
            lens.reset()
            session = -1
            return fov
        }
        if (session != player.id || seconds > 1.0) lens.reset()
        session = player.id
        val amount = game.options.fovEffectScale().get()
        if (amount == 0.0) {
            lens.reset()
            return fov
        }
        val hit = game.hitResult as? BlockHitResult
        val target = if (game.screen == null && hit?.type == HitResult.Type.BLOCK) {
            framing(level, player, hit)
        } else 0.0
        if (target == 0.0 && lens.depth == 0.0) return fov
        val zoom = lens.advance(target, seconds.coerceIn(0.0, 0.1))
        return fov - minOf(fov * zoom * amount, (fov - 25.0).coerceAtLeast(0.0))
    }

    private fun framing(level: ClientLevel, player: LocalPlayer, hit: BlockHitResult): Double {
        val pos = hit.blockPos
        if (level.getBlockState(pos).block !is Workstation) return 0.0
        val station = level.getBlockEntity(pos) as? StationInventory ?: return 0.0
        if (station.actor != player.id) return 0.0
        val age = level.gameTime - station.actionTime
        val strength = when (station) {
            is Mortar -> if (!station[0].isEmpty && age <= 100) 0.57 else 0.0
            is BrewingCauldron -> if (station.active || station.filled && age <= 55) 0.38 else 0.0
            is Alembic -> if (station.active) 0.43 else 0.0
            is WoodenHive -> if (station.dispensing || age <= 30) 0.28 else 0.0
            is DryingRack -> if (age <= 30) 0.28 else 0.0
            else -> 0.0
        }
        val distance = sqrt(player.eyePosition.distanceToSqr(pos.center))
        return strength * StationMotion.ease((distance - 0.85) / 1.3) * StationMotion.ease(4.6 - distance)
    }
}

package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

object BrewingGuide {
    private val stir = Component.translatable("brew.rootandremedy.stir_now")

    fun draw(graphics: GuiGraphics, clock: DeltaTracker) {
        val game = Minecraft.getInstance()
        val level = game.level ?: return
        val player = game.player ?: return
        if (game.options.hideGui || game.screen != null || player.isSpectator || game.cameraEntity !== player) return
        val hit = game.hitResult as? BlockHitResult ?: return
        if (hit.type != HitResult.Type.BLOCK || !level.getBlockState(hit.blockPos).hasBlockEntity()) return
        val pot = level.getBlockEntity(hit.blockPos) as? BrewingCauldron ?: return
        val title = pot.stageTitle ?: return
        if (pot.actor != player.id || pot.stirInterval <= 0) return
        val remaining = pot.stirDue - level.gameTime - clock.getGameTimeDeltaPartialTick(false)
        val progress = (1f - remaining / pot.stirInterval).coerceIn(0f, 1f)
        val center = graphics.guiWidth() / 2
        val half = (game.font.width(title) / 2 + 6).coerceIn(56, center - 4)
        val ready = remaining <= 0
        val color = if (ready) 0xff86eac7.toInt() else 0xffedc274.toInt()
        graphics.fill(center - half, 5, center + half, 21, 0xb012100d.toInt())
        graphics.drawCenteredString(game.font, title, center, 8, 0xffedc274.toInt())
        graphics.fill(center - half, 19, center - half + (2 * half * progress).toInt(), 21, color)
        if (ready) graphics.drawCenteredString(game.font, stir, center, 24, color)
    }
}

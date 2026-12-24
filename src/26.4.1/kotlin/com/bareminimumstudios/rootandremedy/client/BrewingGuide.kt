package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component

object BrewingGuide {
    private val stir = Component.translatable("brew.rootandremedy.stir_now")

    fun draw(graphics: GuiGraphicsExtractor, pot: BrewingCauldron, partial: Float) {
        val game = Minecraft.getInstance()
        val level = pot.level ?: return
        val player = game.player ?: return
        val title = pot.stageTitle ?: return
        if (pot.actor != player.id || pot.stirInterval <= 0) return
        val remaining = pot.stirDue - level.gameTime - partial
        val progress = (1f - remaining / pot.stirInterval).coerceIn(0f, 1f)
        val center = graphics.guiWidth() / 2
        val half = (game.font.width(title) / 2 + 6).coerceIn(56, center - 4)
        val ready = remaining <= 0
        val color = if (ready) 0xff86eac7.toInt() else 0xffedc274.toInt()
        graphics.fill(center - half, 5, center + half, 21, 0xb012100d.toInt())
        graphics.centeredText(game.font, title, center, 8, 0xffedc274.toInt())
        graphics.fill(center - half, 19, center - half + (2 * half * progress).toInt(), 21, color)
        if (ready) graphics.centeredText(game.font, stir, center, 24, color)
    }
}

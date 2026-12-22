package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

object PreparationRendering {
    val pestle = remedyId("block/pestle")
    val stirrer = remedyId("block/stirrer")

    fun tooltip(stack: ItemStack, lines: MutableList<Component>) {
        stack.get(RemedyComponents.coating)?.let { oil ->
            val effect = Component.translatable(oil.effect.toLanguageKey("effect"))
            lines.add(Component.translatable("tooltip.rootandremedy.coating", effect, oil.charges)
                .withStyle(ChatFormatting.GOLD))
        }
        if (stack.get(RemedyComponents.dried) == true) {
            lines.add(Component.translatable("tooltip.rootandremedy.dried").withStyle(ChatFormatting.GOLD))
        }
        stack.get(RemedyComponents.ground)?.let { grind ->
            val grade = Component.translatable("grind.rootandremedy.${grind.consistency.ordinal}")
            lines.add(Component.translatable("tooltip.rootandremedy.ground", grade, grind.accuracy)
                .withStyle(ChatFormatting.GRAY))
        }
    }
}

class MortarRenderer(private val pestle: () -> BakedModel) : BlockEntityRenderer<Mortar> {
    private var tool = ItemStack.EMPTY

    override fun render(
        mortar: Mortar, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val game = Minecraft.getInstance()
        val level = mortar.level ?: return
        val progress = ((level.gameTime - mortar.lastStroke + partial) / 3.0).coerceIn(0.0, 1.0)
        val angle = StationMotion.sweep(mortar.previousSector, mortar.grind.sector, progress)
        val press = if (mortar.grind.turns == 0) 0.0 else sin(progress * PI)
        if (!mortar[0].isEmpty) {
            pose.pushPose()
            pose.translate(0.5, 0.33, 0.5)
            pose.mulPose(Axis.XP.rotationDegrees(86f))
            pose.mulPose(Axis.ZP.rotation((angle * 0.5).toFloat()))
            val size = (0.26f - 0.009f * mortar.grind.turns).coerceAtLeast(0.14f)
            pose.scale(size, size, size)
            game.itemRenderer.renderStatic(mortar[0], ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0)
            pose.popPose()
        }
        if (tool.isEmpty) tool = ItemStack(mortar.blockState.block)
        pose.pushPose()
        pose.translate(0.5625 + cos(angle) * 0.091, -press * 0.034, 0.4375 + sin(angle) * 0.091)
        pose.translate(0.4375, 0.31, 0.5625)
        pose.mulPose(Axis.ZP.rotationDegrees((press * 16 * cos(angle)).toFloat()))
        pose.mulPose(Axis.XP.rotationDegrees((press * 16 * sin(angle)).toFloat()))
        pose.translate(-0.4375, -0.31, -0.5625)
        pose.translate(0.0, 0.5, 0.0)
        game.itemRenderer.render(
            tool, ItemDisplayContext.NONE, false,
            pose, buffers, light, overlay, pestle()
        )
        pose.popPose()
    }
}

class RackRenderer : BlockEntityRenderer<DryingRack> {
    override fun render(
        rack: DryingRack, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        for (i in 0..3) {
            val stack = rack[i]
            if (stack.isEmpty) continue
            pose.pushPose()
            pose.translate(0.125 + i * 0.25, 0.52, 0.5)
            val time = ((rack.level?.gameTime ?: 0) % 120 + partial) * PI / 60
            val sway = (sin(time + i * 0.9) * 2.5).toFloat()
            pose.translate(0.0, 0.15, 0.0)
            pose.mulPose(Axis.ZP.rotationDegrees(180f + sway))
            pose.translate(0.0, 0.15, 0.0)
            pose.mulPose(Axis.YP.rotationDegrees(if (i % 2 == 0) 25f else -25f))
            val scale = if (stack.has(RemedyComponents.dried)) 0.27f else 0.34f
            pose.scale(scale, scale, scale)
            Minecraft.getInstance().itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                pose, buffers, rack.level, i)
            pose.popPose()
        }
    }
}

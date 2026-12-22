package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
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
    override fun render(
        mortar: Mortar, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val game = Minecraft.getInstance()
        val level = mortar.level ?: return
        if (!mortar[0].isEmpty) {
            pose.pushPose()
            pose.translate(0.5, 0.32, 0.5)
            pose.mulPose(Axis.XP.rotationDegrees(90f))
            pose.scale(0.24f, 0.24f, 0.24f)
            game.itemRenderer.renderStatic(mortar[0], ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0)
            pose.popPose()
        }
        val progress = ((level.gameTime - mortar.lastStroke + partial) / 5.0).coerceIn(0.0, 1.0)
        val angle = mortar.grind.sector * PI / 4
        val press = if (mortar.grind.turns == 0) 0.0 else sin(progress * PI)
        pose.pushPose()
        pose.translate(0.56 + cos(angle) * 0.06, -press * 0.045, 0.44 + sin(angle) * 0.06)
        pose.translate(0.4375, 0.31, 0.5625)
        pose.mulPose(Axis.ZP.rotationDegrees((press * 16 * cos(angle)).toFloat()))
        pose.mulPose(Axis.XP.rotationDegrees((press * 16 * sin(angle)).toFloat()))
        pose.translate(-0.4375, -0.31, -0.5625)
        pose.translate(0.0, 0.5, 0.0)
        game.itemRenderer.render(
            ItemStack(mortar.blockState.block), ItemDisplayContext.NONE, false,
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
            pose.mulPose(Axis.ZP.rotationDegrees(180f))
            pose.mulPose(Axis.YP.rotationDegrees(if (i % 2 == 0) 25f else -25f))
            val scale = if (stack.has(RemedyComponents.dried)) 0.27f else 0.34f
            pose.scale(scale, scale, scale)
            Minecraft.getInstance().itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                pose, buffers, rack.level, i)
            pose.popPose()
        }
    }
}

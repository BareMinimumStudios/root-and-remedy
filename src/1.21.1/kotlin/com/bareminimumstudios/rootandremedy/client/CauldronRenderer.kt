package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

class CauldronRenderer(private val stirrer: () -> BakedModel) : BlockEntityRenderer<BrewingCauldron> {
    override fun render(
        pot: BrewingCauldron, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val level = pot.level ?: return
        if (pot.filled) {
            val height = 0.53f + 0.055f * pot.fill
            liquidSurface(pose, buffers, light, overlay, pot.color, height, 0.125f, 0.125f, 0.875f, 0.875f)
        }
        val stroke = ((level.gameTime - pot.lastStir + partial) / 12f).coerceIn(0f, 1f)
        pose.pushPose()
        pose.translate(0.5, 0.5, 0.5)
        pose.mulPose(Axis.YP.rotationDegrees(stroke * 360f))
        Minecraft.getInstance().itemRenderer.render(ItemStack(pot.blockState.block), ItemDisplayContext.NONE,
            false, pose, buffers, light, overlay, stirrer())
        pose.popPose()
    }
}

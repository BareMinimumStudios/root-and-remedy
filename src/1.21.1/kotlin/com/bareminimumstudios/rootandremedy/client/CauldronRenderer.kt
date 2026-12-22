package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

class CauldronRenderer(private val stirrer: () -> BakedModel) : BlockEntityRenderer<BrewingCauldron> {
    override fun render(
        pot: BrewingCauldron, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val level = pot.level ?: return
        if (pot.filled) {
            val height = 0.53f + 0.055f * pot.fill
            val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.withDefaultNamespace("block/water_still"))
            val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
            fun corner(x: Float, z: Float, u: Float, v: Float) {
                vertices.addVertex(pose.last(), x, height, z).setColor(pot.color or -0x1000000)
                    .setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 1f, 0f)
            }
            corner(0.125f, 0.125f, sprite.u0, sprite.v0)
            corner(0.125f, 0.875f, sprite.u0, sprite.v1)
            corner(0.875f, 0.875f, sprite.u1, sprite.v1)
            corner(0.875f, 0.125f, sprite.u1, sprite.v0)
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

package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.core.Direction
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.TripWireHookBlock

class HiveRenderer : BlockEntityRenderer<WoodenHive> {
    override fun render(
        hive: WoodenHive, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val game = Minecraft.getInstance()
        val tap = Blocks.TRIPWIRE_HOOK.defaultBlockState()
            .setValue(TripWireHookBlock.FACING, Direction.NORTH)
            .setValue(TripWireHookBlock.POWERED, hive.dispensing)
        pose.pushPose()
        pose.translate(0.5, 0.63, -0.34)
        pose.scale(0.68f, 0.68f, 0.68f)
        game.itemRenderer.render(ItemStack(Blocks.TRIPWIRE_HOOK), ItemDisplayContext.NONE, false,
            pose, buffers, light, overlay, game.blockRenderer.getBlockModel(tap))
        pose.popPose()
        if (!hive[0].isEmpty) {
            pose.pushPose()
            pose.translate(0.5, 0.2, -0.26)
            pose.scale(0.45f, 0.45f, 0.45f)
            game.itemRenderer.renderStatic(hive[0], ItemDisplayContext.FIXED, light, overlay, pose, buffers, hive.level, 0)
            pose.popPose()
        }
        pose.pushPose()
        pose.mulPose(Axis.XP.rotationDegrees(-90f))
        if (hive.fullness > 0) {
            liquidSurface(pose, buffers, light, overlay, hive.color, 0.003f, 0.13f, 0.2f, 0.19f, 0.2f + hive.fullness * 0.11f)
        }
        if (hive.dispensing) {
            val progress = (((hive.level?.gameTime ?: 0) % 10) + partial) / 10f
            liquidSurface(pose, buffers, light, overlay, hive.color, 0.26f,
                0.482f, 0.50f - progress * 0.2f, 0.518f, 0.56f - progress * 0.2f)
        }
        pose.popPose()
    }
}

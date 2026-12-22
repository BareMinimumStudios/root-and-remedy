package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.mojang.blaze3d.vertex.PoseStack
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu

class AlembicRenderer : BlockEntityRenderer<Alembic> {
    override fun render(
        still: Alembic, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val level = still.level ?: return
        val age = level.gameTime - still.pourAt + partial
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        val tap = PourRendering(pose, buffers, light, overlay)
        pose.translate(13.45f, 0f, 13f)
        if (age in 0f..28f) tap.bottle(age, still.pourColor, 0.79f, 6.4f)
        val opening = when {
            still.collecting -> StationMotion.ease((level.gameTime - still.actionTime + partial) / 6.0)
            age in 0f..28f -> 1 - StationMotion.ease((age - 18) / 6.0)
            else -> 0.0
        }
        tap.valve(7.95f, opening)
        pose.popPose()
        if (!still.active) return
        val cycle = (level.gameTime % 12 + partial) / 12f
        val pulse = 0.014f * sin(cycle * 3.141593f)
        liquidSurface(pose, buffers, light, overlay, still.color, 0.598f,
            0.18f - pulse, 0.39f - pulse, 0.395f + pulse, 0.61f + pulse)
        if (!still.collecting) return
        val front = 0.46f + cycle * 0.29f
        liquidSurface(pose, buffers, light, overlay, still.color, 0.515f, front, 0.465f, front + 0.035f, 0.49f)
        liquidSurface(pose, buffers, light, overlay, still.color, 0.535f, 0.81f, 0.47f, 0.87f, 0.53f)
        val height = 0.39f - cycle * cycle * 0.18f
        pose.pushPose()
        pose.translate(0.84f, height, 0.5f)
        val diameter = 0.036f + cycle * 0.02f
        PourRendering(pose, buffers, light, overlay).box(-0.02f, 0f, -0.02f, 0.04f, diameter, 0.04f, still.color)
        pose.popPose()
    }
}

internal fun liquidSurface(
    pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int, color: Int,
    height: Float, west: Float, north: Float, east: Float, south: Float,
    slopeX: Float = 0f, slopeZ: Float = 0f
) {
    val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
        .apply(ResourceLocation.withDefaultNamespace("block/water_still"))
    val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
    fun corner(x: Float, z: Float, u: Float, v: Float) {
        val rise = if (x == west) -slopeX else slopeX
        val tilt = if (z == north) -slopeZ else slopeZ
        vertices.addVertex(pose.last(), x, height + rise + tilt, z).setColor(color or -0x1000000)
            .setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 1f, 0f)
    }
    corner(west, north, sprite.u0, sprite.v0)
    corner(west, south, sprite.u0, sprite.v1)
    corner(east, south, sprite.u1, sprite.v1)
    corner(east, north, sprite.u1, sprite.v0)
}

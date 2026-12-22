package com.bareminimumstudios.rootandremedy.client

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
        if (!still.active) return
        val level = still.level ?: return
        val cycle = (level.gameTime % 12 + partial) / 12f
        val pulse = 0.014f * sin(cycle * 3.141593f)
        liquidSurface(pose, buffers, light, overlay, still.color, 0.598f,
            0.18f - pulse, 0.39f - pulse, 0.395f + pulse, 0.61f + pulse)
        if (!still.collecting) return
        val front = 0.46f + cycle * 0.29f
        liquidSurface(pose, buffers, light, overlay, still.color, 0.515f, front, 0.465f, front + 0.035f, 0.49f)
        liquidSurface(pose, buffers, light, overlay, still.color, 0.535f, 0.81f, 0.47f, 0.87f, 0.53f)
        val height = 0.39f - cycle * cycle * 0.18f
        val spread = 0.012f * sin(cycle * 3.141593f)
        liquidSurface(pose, buffers, light, overlay, still.color, height, 0.825f, 0.485f, 0.855f, 0.515f)
        liquidSurface(pose, buffers, light, overlay, still.color, 0.205f + spread, 0.75f, 0.415f, 0.925f, 0.585f)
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

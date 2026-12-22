package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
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
        val now = still.level?.gameTime ?: return
        val age = now - still.pourAt + partial
        val pouring = age in 0f..28f && !still.active
        val elapsed = still.time(now, partial)
        val transfer = when {
            still.collecting -> still.collection(now, partial)
            pouring -> 1f
            else -> 0f
        }
        val drain = StationMotion.ease((age - 6) / 15.0).toFloat()
        val charge = if (still.active) StationMotion.ease(elapsed / 8.0).toFloat() else 0f
        val heat = sin(elapsed * 0.45f) * 0.012f
        val color = if (pouring) still.pourColor else still.color
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        val tap = PourRendering(pose, buffers, light, overlay)
        val glass = tap.glass
        pose.pushPose()
        pose.translate(4.6f, 0f, 8f)
        glass.kettleCap()
        pose.translate(0f, 5.44f, 0f)
        glass.vessel(Vessel.BOILER, charge * (0.94f + heat) * (1 - transfer), still.color)
        pose.popPose()

        // One travelling column passes through both transparent sections of the condenser.
        val phase = if (still.collecting) (now - still.actionTime + partial).coerceAtLeast(0f) % 21 else 0f
        val front = phase * 0.49f
        val back = (front - 2.1f).coerceAtLeast(0f)
        pose.pushPose()
        pose.translate(5.48f, 11.38f, 8f)
        pose.mulPose(Axis.ZP.rotationDegrees(-90f))
        glass.tube(7.09f, 0.59f, color, back.coerceAtMost(7.09f), front.coerceAtMost(7.09f))
        pose.popPose()

        pose.pushPose()
        pose.translate(13.45f, 10.5f, 8f)
        pose.mulPose(Axis.XP.rotationDegrees(180f))
        glass.tube(0.77f, 0.59f, color, (back - 7.09f).coerceIn(0f, 0.77f), (front - 7.09f).coerceIn(0f, 0.77f))
        pose.popPose()

        pose.pushPose()
        pose.translate(13.45f, 5.65f, 8f)
        val fill = if (pouring) 1 - drain else transfer
        val surface = glass.vessel(Vessel.RECEIVER, fill, color)
        if (phase > 16f) {
            val fall = (phase - 16f) / 5f
            val y = 4.08f - fall * fall * (4.08f - surface)
            tap.box(-0.22f, y, -0.22f, 0.44f, 0.52f, 0.44f, color)
        }
        pose.popPose()

        pose.translate(9.75f, 0f, 14.4f)
        if (pouring) tap.bottle(age, color, still.pourKind)
        tap.stopcock(if (pouring) StationMotion.ease(age / 5.0) - StationMotion.ease((age - 19) / 5.0) else 0.0)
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

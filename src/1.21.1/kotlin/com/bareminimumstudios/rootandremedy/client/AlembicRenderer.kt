package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.PairedStation
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.Minecraft
import com.mojang.math.Axis
import kotlin.math.sin
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer

class AlembicRenderer : BlockEntityRenderer<Alembic> {
    override fun render(
        still: Alembic, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        (Minecraft.getInstance().screen as? StationFocus)?.renderFolio(still, pose, buffers, light)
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
        if (PairedStation.expanded(still.blockState)) {
            val scale = PairedStation.scale(still.blockState)
            pose.translate(8f, 0f, 8f)
            pose.mulPose(Axis.YP.rotationDegrees(-PairedStation.facing(still.blockState).toYRot()))
            pose.translate(8f, 0f, 0f)
            pose.scale(scale, scale, scale)
            pose.translate(-8.05f, 0f, -8f)
        }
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
        val coolingOffset = (still.cooling - still.coolingTarget).coerceIn(-3, 3)
        val back = (front - (2.1f + coolingOffset * 0.5f)).coerceAtLeast(0f)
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

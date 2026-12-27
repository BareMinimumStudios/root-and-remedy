package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.station.PairedStation
import com.bareminimumstudios.rootandremedy.station.RemedyDisplay
import com.mojang.math.Axis
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.core.component.DataComponents

class RemedyDisplayRenderer : BlockEntityRenderer<RemedyDisplay> {
    private data class Spot(val x: Float, val z: Float, val yaw: Float)

    // Keep the widest cloth hems apart even when turned toward each other.
    private val arrangements = arrayOf(
        arrayOf(Spot(8f, 8f, -8f)),
        arrayOf(Spot(5.3f, 9.2f, -12f), Spot(10.7f, 6.8f, 14f)),
        arrayOf(Spot(5f, 9.6f, -12f), Spot(10.6f, 10.8f, 9f), Spot(8.8f, 4.9f, 17f))
    )

    override fun render(
        display: RemedyDisplay, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val count = display.count
        if (count == 0) return
        val brush = PourRendering(pose, buffers, light, overlay)
        for (i in 0 until count) {
            val stack = display[i]
            val medicine = stack.item as? Medicine ?: continue
            val color = stack.get(RemedyComponents.batch)?.color ?: stack.get(DataComponents.DYED_COLOR)?.rgb ?: 0xd99937
            val spot = arrangements[count - 1][i]
            pose.pushPose()
            pose.translate(0.5f, 0f, 0.5f)
            pose.mulPose(Axis.YP.rotationDegrees(-PairedStation.facing(display.blockState).toYRot()))
            pose.translate((spot.x - 8f) / 16f, 0f, (spot.z - 8f) / 16f)
            pose.mulPose(Axis.YP.rotationDegrees(spot.yaw))
            pose.scale(0.04375f, 0.04375f, 0.04375f)
            brush.pour(1f, color, 0f, Vessel.forProduct(medicine.kind))
            pose.popPose()
        }
    }
}

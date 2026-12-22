package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu

class HiveRenderer : BlockEntityRenderer<WoodenHive> {
    override fun render(
        hive: WoodenHive, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val now = hive.level?.gameTime ?: return
        val progress = if (hive.dispensing) hive.progress(now, partial) else 0f
        val valve = StationMotion.ease(progress * 14.0) - StationMotion.ease((progress - 0.82) * 12)
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        hood(pose, buffers, light, overlay)
        val tap = PourRendering(pose, buffers, light, overlay)
        val drained = ((progress - 0.06f) / 0.81f).coerceIn(0f, 1f)
        val height = hive.fullness * 0.9f * (1 - drained)
        tap.box(3.25f, 11.25f, 14.13f, 9.5f, height, 0.81f, honeyTint(hive.color), true)
        pose.pushPose()
        pose.translate(8f, 9.75f, 17.5f)
        tap.valve(0f, valve)
        pose.popPose()
        pose.pushPose()
        if (!hive[0].isEmpty) {
            val full = hive[0].has(RemedyComponents.honey)
            val enter = if (full || hive.dispensing) 0.0 else 1 - StationMotion.ease((now - hive.actionTime + partial) / 7.0)
            pose.translate(8.0, 1.0 + enter * 2, 17.5 + enter * 6)
            val color = hive[0].get(DataComponents.DYED_COLOR)?.rgb() ?: hive.color
            tap.jar(if (full) 1f else progress, honeyTint(color), 6.75f, true)
        }
        pose.popPose()
        window(pose, buffers, light, overlay)
        pose.popPose()
    }

    // Keep the vanilla honey's highlights, with a light tint from the flower variety.
    private fun honeyTint(color: Int) = (color and 0xfcfcfc) / 4 + 0xbfbfbf

    // The four hips share exact corners. Crop the UVs toward the ridge instead of
    // squeezing a whole strip of straw into the narrow end of each trapezoid.
    private fun hood(pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(straw)
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        pose.pushPose()
        pose.translate(8f, 0f, 8f)
        for (side in 0..3) {
            fun point(x: Float, y: Float, z: Float, v: Float, ny: Float, nz: Float, color: Int) {
                val u = sprite.getU(0.5f + x / 18.5f)
                vertices.addVertex(pose.last(), x, y, z).setColor(color or -0x1000000)
                    .setUv(u, sprite.getV(v / 16)).setOverlay(overlay).setLight(light)
                    .setNormal(pose.last(), 0f, ny, nz)
            }
            val color = if (side % 2 == 0) 0xe5c9be else 0xc7ad90
            // Overlap the lower course by a fraction of a pixel along the same slope.
            point(-9.25f, 18.35f, 9.25f, 11f, 0.79f, 0.61f, color)
            point(9.25f, 18.35f, 9.25f, 11f, 0.79f, 0.61f, color)
            point(6.2f, 20.73f, 6.2f, 7.2f, 0.79f, 0.61f, color)
            point(-6.2f, 20.73f, 6.2f, 7.2f, 0.79f, 0.61f, color)
            point(-6.35f, 20.61f, 6.35f, 7.4f, 0f, 1f, 0xa18465)
            point(6.35f, 20.61f, 6.35f, 7.4f, 0f, 1f, 0xa18465)
            point(6.35f, 20.84f, 6.35f, 7.2f, 0f, 1f, 0xbf966b)
            point(-6.35f, 20.84f, 6.35f, 7.2f, 0f, 1f, 0xbf966b)
            point(-6.35f, 20.84f, 6.35f, 10f, 0.79f, 0.61f, color)
            point(6.35f, 20.84f, 6.35f, 10f, 0.79f, 0.61f, color)
            point(2f, 24f, 2f, 4.6f, 0.79f, 0.61f, color)
            point(-2f, 24f, 2f, 4.6f, 0.79f, 0.61f, color)
            point(-9.25f, 17.72f, 9.25f, 12f, 0f, 1f, 0xb88763)
            point(9.25f, 17.72f, 9.25f, 12f, 0f, 1f, 0xb88763)
            point(9.25f, 18.35f, 9.25f, 11f, 0f, 1f, 0xe7bd8c)
            point(-9.25f, 18.35f, 9.25f, 11f, 0f, 1f, 0xe7bd8c)
            point(-9.25f, 17.72f, 9.25f, 11f, -1f, 0f, 0x896246)
            point(-7f, 17.72f, 7f, 9f, -1f, 0f, 0x896246)
            point(7f, 17.72f, 7f, 9f, -1f, 0f, 0x896246)
            point(9.25f, 17.72f, 9.25f, 11f, -1f, 0f, 0x896246)
            pose.mulPose(Axis.YP.rotationDegrees(90f))
        }
        pose.popPose()
    }

    // The pane sits forward of the liquid. Its rim keeps the glass readable when the hive is empty.
    private fun window(pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
        val vertices = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS))
        fun pane(texture: ResourceLocation, z: Float, tint: Int) {
            val sprite = atlas.apply(texture)
            fun corner(x: Float, y: Float, u: Float, v: Float) {
                vertices.addVertex(pose.last(), x, y, z).setColor(tint).setUv(u, v)
                    .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 0f, 1f)
            }
            corner(2.75f, 10.75f, sprite.u0, sprite.v1)
            corner(13.25f, 10.75f, sprite.u1, sprite.v1)
            corner(13.25f, 16.25f, sprite.u1, sprite.v0)
            corner(2.75f, 16.25f, sprite.u0, sprite.v0)
        }
        pane(tinted, 15.36f, 0x65ffffff)
        pane(glass, 15.39f, 0xb0c9e7ff.toInt())
    }

    private val straw = ResourceLocation.withDefaultNamespace("block/stripped_bamboo_block")
    private val glass = ResourceLocation.withDefaultNamespace("block/glass")
    private val tinted = ResourceLocation.withDefaultNamespace("block/light_blue_stained_glass")
}

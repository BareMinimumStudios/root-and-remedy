package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.model.geom.ModelLayers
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
        val level = hive.level ?: return
        val now = level.gameTime
        val progress = if (hive.dispensing) hive.progress(now, partial) else 0f
        val valve = StationMotion.ease(progress * 14.0) - StationMotion.ease((progress - 0.91) * 12)
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        if (hive.blockState.`is`(PreparationStations.block("wooden_hive"))) hood(pose, buffers, light, overlay)
        val tap = PourRendering(pose, buffers, light, overlay)
        val drained = ((progress - 0.06f) / 0.81f).coerceIn(0f, 1f)
        val height = hive.fullness * 0.9f * (1 - drained)
        tap.box(3.25f, 11.25f, 14.13f, 9.5f, height, 0.81f, hive.color, true)
        tap.hiveHandle(valve)
        if (height > 0.2f) {
            val glint = JarMaterial.tone(hive.color, 234)
            tap.box(4.2f, 11.25f + height * 0.58f, 14.94f, 1.62f, height * 0.19f, 0.05f, glint)
            tap.box(9.45f, 11.25f + height * 0.32f, 14.94f, 2.14f, height * 0.21f, 0.05f, glint)
        }
        pose.pushPose()
        if (!hive[0].isEmpty) {
            val full = hive[0].has(RemedyComponents.honey)
            val enter = if (full || hive.dispensing) 0.0 else 1 - StationMotion.ease((now - hive.actionTime + partial) / 7.0)
            val draw = if (full) 1.0 else StationMotion.ease((progress - 0.94) / 0.06)
            pose.translate(8.0, 1.0 + enter * 0.6, 17.5 + enter * 6 + draw * 1.15)
            val color = hive[0].get(DataComponents.DYED_COLOR)?.rgb() ?: hive.color
            tap.pour(if (full) 1f else progress, color, Vessel.HONEY.nozzle, Vessel.HONEY)
        }
        pose.popPose()
        window(pose, buffers, light, overlay)
        // A wall behind the entrance obstructs the flight path.
        if (hive.residents > 0 && level.isDay && !level.isRaining &&
            !level.getBlockState(hive.blockPos.north()).isSolidRender(level, hive.blockPos.north())) {
            for (index in 0 until hive.residents) {
                visitor(pose, buffers, light, overlay, now, partial, hive.blockPos.asLong(), index)
            }
        }
        pose.popPose()
    }

    // A rendering-only vanilla bee visits a landing board. No entity is spawned or ticked.
    private val bee by lazy { Minecraft.getInstance().entityModels.bakeLayer(ModelLayers.BEE).getChild("bone") }
    private val beeTexture = ResourceLocation.withDefaultNamespace("textures/entity/bee/bee.png")

    private fun visitor(pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int,
        ticks: Long, partial: Float, seed: Long, index: Int
    ) {
        // Each resident rests indoors between foraging flights. Vary the lane, arc and pace on every trip.
        val clock = ticks + ((seed xor (seed ushr 31) xor (seed ushr 12)) and 127L) + index * 83
        val period = 224 + index * 33
        val flight = clock / period
        var state = seed xor (flight * 1931 + index * 673L)
        fun noise(): Double {
            state = state * 6364136223846793005L + 1442695040888963407L
            return (state ushr 40) / 16777216.0
        }
        val span = 105 + (noise() * 63).toInt()
        val time = clock % period + partial
        if (time >= span) return
        val side = if (noise() < 0.5) 1 else -1
        val reach = 10.5 + noise() * 3.4
        val spread = 5.1 + noise() * 4.5
        val height = 1.4 + noise() * 4.6
        val phase = noise() * PI * 2
        val t = time / span.toDouble()
        val arc = PI * t
        val distance = sin(arc)
        val lift = StationMotion.ease((distance - 0.41) / 0.55)
        val sway = sin(arc * 3 + phase)
        val lane = (index - 1) * 0.97
        val x = 8 + lane + side * lift * (spread + 1.45 * sway)
        val z = 4.6 - reach * distance - lift * sin(arc * 4 + phase)
        val y = 9.25 + lift * (height + 0.61 * sin(time * 0.17 + phase))
        val turn = StationMotion.ease((t - 0.32) / 0.36)
        val yaw = side * (-180 * turn - 36 * lift * cos(arc * 3 + phase))
        pose.pushPose()
        pose.translate(x, y, z)
        pose.mulPose(Axis.YP.rotationDegrees(yaw.toFloat()))
        pose.mulPose(Axis.ZP.rotationDegrees((lift * 11 * sway).toFloat()))
        val size = (1.86 * StationMotion.ease((4.6 - z) / 1.4)).toFloat()
        if (size > 0.01f) {
            pose.scale(size, -size, size)
            bee.y = 0f
            val beat = sin(time * 2.1f) * (0.19f + lift.toFloat() * 0.7f)
            bee.getChild("right_wing").zRot = beat
            bee.getChild("left_wing").zRot = -beat
            bee.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(beeTexture)), light, overlay)
        }
        pose.popPose()
    }

    // The four hips share exact corners. Crop the UVs toward the ridge instead of
    // squeezing a whole strip of straw into the narrow end of each trapezoid.
    private fun hood(pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(straw)
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        pose.pushPose()
        pose.translate(8f, 0f, 8f)
        for (side in 0..3) {
            fun point(x: Float, y: Float, z: Float, u: Float, v: Float, color: Int, ny: Float = 0.79f, nz: Float = 0.61f) {
                vertices.addVertex(pose.last(), x, y, z).setColor(color or -0x1000000)
                    .setUv(sprite.getU(u / 16), sprite.getV(v / 16)).setOverlay(overlay).setLight(light)
                    .setNormal(pose.last(), 0f, ny, nz)
            }
            // Use vertical oak grain for the straw and shade the courses toward the eaves.
            val color = if (side % 2 == 0) 0xeaf4ca else 0xcbdbb7
            point(-9.25f, 18.35f, 9.25f, 0.02f, 10.82f, color)
            point(9.25f, 18.35f, 9.25f, 15.98f, 10.82f, color)
            point(2f, 24f, 2f, 9.73f, 4.16f, color)
            point(-2f, 24f, 2f, 6.27f, 4.16f, color)
            point(-9.25f, 17.86f, 9.25f, 0.02f, 10.84f, 0xa59173, 0f, 1f)
            point(9.25f, 17.86f, 9.25f, 15.98f, 10.84f, 0xa59173, 0f, 1f)
            point(9.25f, 18.35f, 9.25f, 15.98f, 10.24f, 0xdacd94, 0f, 1f)
            point(-9.25f, 18.35f, 9.25f, 0.02f, 10.24f, 0xdacd94, 0f, 1f)
            point(-9.25f, 17.86f, 9.25f, 0.02f, 10f, 0x897752, -1f, 0f)
            point(-7f, 17.86f, 7f, 2f, 7f, 0x897752, -1f, 0f)
            point(7f, 17.86f, 7f, 14f, 7f, 0x897752, -1f, 0f)
            point(9.25f, 17.86f, 9.25f, 15.98f, 10f, 0x897752, -1f, 0f)

            // Thin staggered bundles follow the same pitch, with loose tips beyond the eaves.
            for (course in 0..2) {
                val count = 19 - course * 5
                for (i in 0 until count) {
                    val seed = i * 37 + course * 11 + side * 17
                    val x = (i - (count - 1) * 0.5f) * 0.91f
                    val edge = 9.58f - course * 2.15f - seed % 7 * 0.095f
                    val start = maxOf(2.13f, edge - 3.25f, abs(x) + 0.47f)
                    if (start > edge - 0.24f) continue
                    val width = 0.29f + seed % 3 * 0.068f
                    val u = (seed % 14).toFloat() + 0.04f
                    val tint = when (seed % 4) {
                        0 -> 0xc5d1ae
                        1 -> 0xf8ffd9
                        2 -> 0xdee9bd
                        else -> color
                    }
                    fun rise(z: Float) = 24f - (z - 2f) * (5.65f / 7.25f) + (course + 1) * 0.075f
                    point(x - width, rise(edge), edge, u, 10.8f, tint)
                    point(x + width, rise(edge), edge, u + 1.5f, 10.8f, tint)
                    point(x + width, rise(start), start, u + 1.5f, 5.2f, tint)
                    point(x - width, rise(start), start, u, 5.2f, tint)
                }
            }
            pose.mulPose(Axis.YP.rotationDegrees(90f))
        }
        pose.popPose()
    }

    // The pane sits forward of the liquid. Its rim keeps the glass readable when the hive is empty.
    private fun window(pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
        val vertices = buffers.getBuffer(Sheets.translucentCullBlockSheet())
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
        pane(tinted, 15.38f, 0xabffffff.toInt())
    }

    private val straw = ResourceLocation.withDefaultNamespace("block/stripped_oak_log")
    private val tinted = ResourceLocation.withDefaultNamespace("block/light_blue_stained_glass")
}

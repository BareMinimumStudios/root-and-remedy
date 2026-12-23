package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.station.PairedStation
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
    fun renderItem(wooden: Boolean, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        if (wooden) hood(pose, buffers, light, overlay)
        PourRendering(pose, buffers, light, overlay).hiveHandle(0.0)
        window(pose, buffers, light, overlay)
        pose.popPose()
    }

    override fun render(
        hive: WoodenHive, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        (Minecraft.getInstance().screen as? StationFocus)?.renderFolio(hive, pose, buffers, light)
        val level = hive.level ?: return
        val now = level.gameTime
        val progress = if (hive.dispensing) hive.progress(now, partial) else 0f
        val valve = StationMotion.ease(progress * 14.0) - StationMotion.ease((progress - 0.91) * 12)
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        val state = hive.blockState
        val tall = PairedStation.expanded(state)
        val scale = PairedStation.scale(state)
        val lift = PairedStation.trunkLift(state)
        if (tall) {
            pose.translate(8f, lift, 8f)
            pose.mulPose(Axis.YP.rotationDegrees(-PairedStation.facing(state).toYRot()))
            pose.scale(scale, scale, scale)
            pose.translate(-8f, 0f, -8f)
        }
        if (state.`is`(PreparationStations.block("wooden_hive"))) hood(pose, buffers, light, overlay)
        val tap = PourRendering(pose, buffers, light, overlay)
        val drained = ((progress - 0.06f) / 0.81f).coerceIn(0f, 1f)
        val fill = hive.fullness * 0.2f * (1 - drained)
        tap.glass.honeyWindow(fill, hive.color, if (hive.dispensing) hive.color else hive.residueColor)
        tap.hiveHandle(valve)
        if (fill > 0.4f) {
            val gleam = ((now + (hive.blockPos.asLong() and 127L)) % 89 + partial) / 89.0
            val shine = (1.0 - abs(gleam - 0.5) * 12).coerceAtLeast(0.0).toFloat()
            if (shine > 0f) tap.box(10.35f, 12.64f, 15.28f, 0.45f, 0.45f * shine, 0.02f, 0xffefaf)
        }
        pose.pushPose()
        if (!hive[0].isEmpty) {
            val full = hive[0].has(RemedyComponents.honey)
            val enter = if (full || hive.dispensing) 0.0 else 1 - StationMotion.ease((now - hive.actionTime + partial) / 7.0)
            val draw = if (full) 1.0 else StationMotion.ease((progress - 0.94) / 0.06)
            pose.translate(8.0, 1.0 - lift / scale + enter * 0.6, 17.5 + enter * 6 + draw * 1.15)
            val color = hive[0].get(DataComponents.DYED_COLOR)?.rgb() ?: hive.color
            tap.pour(if (full) 1f else progress, color, Vessel.HONEY.nozzle + lift / scale, Vessel.HONEY)
        }
        pose.popPose()
        window(pose, buffers, light, overlay)
        // A wall behind the entrance obstructs the flight path.
        val rear = hive.blockPos.relative(PairedStation.facing(state).opposite).above(if (9.15f * scale + lift >= 16f) 1 else 0)
        if (!hive.natural && hive.open && hive.residents > 0 && level.isDay && !level.isRaining &&
            !level.getBlockState(rear).isSolidRender(level, rear)) {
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
        val lane = (index % 3 - 1) * 0.97
        val x = 8 + lane + side * lift * (spread + 1.45 * sway)
        val z = 3.03 - reach * distance - lift * sin(arc * 4 + phase)
        val y = 9.15 + lift * (height + 0.61 * sin(time * 0.17 + phase))
        val turn = StationMotion.ease((t - 0.32) / 0.36)
        val yaw = side * (-180 * turn - 36 * lift * cos(arc * 3 + phase))
        pose.pushPose()
        pose.translate(x, y, z)
        pose.mulPose(Axis.YP.rotationDegrees(yaw.toFloat()))
        pose.mulPose(Axis.ZP.rotationDegrees((lift * 11 * sway).toFloat()))
        val size = (1.86 * RootAndRemedy.config.beeSize.get() / 100.0 * StationMotion.ease((3.03 - z) / 1.05)).toFloat()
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
        val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
        val binding = atlas.apply(straw)
        val onTop = atlas.apply(thatch)
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        pose.pushPose()
        pose.translate(8f, 0f, 8f)
        for (side in 0..3) {
            var sprite = binding
            fun point(x: Float, y: Float, z: Float, u: Float, v: Float, color: Int, ny: Float = 0.79f, nz: Float = 0.61f) {
                vertices.addVertex(pose.last(), x, y, z).setColor(color or -0x1000000)
                    .setUv(sprite.getU(u / 16), sprite.getV(v / 16)).setOverlay(overlay).setLight(light)
                    .setNormal(pose.last(), 0f, ny, nz)
            }
            // Wrap a continuous layer over the four hips. The ridge fits under the tie.
            val color = if (side % 2 == 0) 0xd4bd95 else 0xc9b48c
            val eave = 8.48f
            val ridge = 1.48f
            fun slope(z: Float) = 23.32f - (z - ridge) * (4.97f / (eave - ridge))
            point(-eave, 18.35f, eave, 0.04f, 13.9f, color)
            point(eave, 18.35f, eave, 15.96f, 13.9f, color)
            point(ridge, 23.32f, ridge, 9.33f, 4.1f, color)
            point(-ridge, 23.32f, ridge, 6.67f, 4.1f, color)
            point(-eave, 17.98f, eave, 0.04f, 14f, 0x927452, 0f, 1f)
            point(eave, 17.98f, eave, 15.96f, 14f, 0x927452, 0f, 1f)
            point(eave, 18.35f, eave, 15.96f, 13.4f, 0xc8aa77, 0f, 1f)
            point(-eave, 18.35f, eave, 0.04f, 13.4f, 0xc8aa77, 0f, 1f)
            point(-eave, 17.98f, eave, 0.04f, 14f, 0x897752, -1f, 0f)
            point(-7f, 17.98f, 7f, 2f, 12f, 0x897752, -1f, 0f)
            point(7f, 17.98f, 7f, 14f, 12f, 0x897752, -1f, 0f)
            point(eave, 17.98f, eave, 15.96f, 14f, 0x897752, -1f, 0f)

            // Short overlapping sheaves, with a few fine ends below the bottom course.
            for (course in 0..2) {
                val half = 7 - 2 * course
                for (i in -half..half) {
                    val seed = (i + 8) * 37 + abs(i * 3 + course) * 7 + course * 11 + side * 17
                    val strand = course == 0 && seed % 5 <= 1
                    val x = i * 1.04f + (seed % 3 - 1) * 0.07f
                    val edge = eave + 0.32f - course * 2.30f - seed % 7 * 0.135f + if (strand) 0.62f else 0f
                    val width = if (strand) 0.29f else 0.475f
                    val start = maxOf(ridge + 0.04f, edge - 1.5f - seed % 6 * 0.23f, abs(x) + width)
                    if (start > edge - 0.25f) continue
                    val u = seed % 13 + 0.16f
                    // Keep the short hay fibres between longer strips of oak grain.
                    val hay = strand || (seed + i * i) % 7 == 1
                    sprite = if (hay) onTop else binding
                    val v = if (hay) 4.06f + (seed % 4) * 0.34f else seed % 10 + 0.06f
                    val tint = if (hay) 0xb69d88 else when (seed % 5) {
                        0 -> 0xb6a484
                        1 -> 0xe5d5b1
                        2 -> 0xf1dba1
                        else -> 0xd2bd99
                    }
                    val raised = (course + 1) * 0.096f
                    val tip = slope(edge) + raised - if (strand) 0.045f else 0f
                    val root = slope(start) + raised
                    val bottom = v + (edge - start) * 1.16f
                    point(x - width, tip, edge, u, bottom, tint)
                    point(x + width, tip, edge, u + width * 2.1f, bottom, tint)
                    point(x + width, root, start, u + width * 2.1f, v, tint)
                    point(x - width, root, start, u, v, tint)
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
        fun pane(texture: ResourceLocation, z: Float, tint: Int,
            left: Float = 3.5f, low: Float = 10.95f, right: Float = 12.5f, high: Float = 16.05f
        ) {
            val sprite = atlas.apply(texture)
            fun corner(x: Float, y: Float, u: Float, v: Float) {
                vertices.addVertex(pose.last(), x, y, z).setColor(tint).setUv(u, v)
                    .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 0f, 1f)
            }
            val u = sprite.getU((right - left) / 16f)
            val v = sprite.getV((high - low) / 16f)
            corner(left, low, sprite.u0, v)
            corner(right, low, u, v)
            corner(right, high, u, sprite.v0)
            corner(left, high, sprite.u0, sprite.v0)
        }
        pane(tinted, 15.34f, 0x10ffffff, 4.21f, 11.65f, 11.79f, 15.35f)
        // Cool glass surrounds the amber without washing out its variety colour.
        pane(rim, 15.56f, 0xff93c6da.toInt(), 3.5f, 10.95f, 4.21f, 16.05f)
        pane(rim, 15.56f, 0xff83aabe.toInt(), 11.79f, 10.95f, 12.5f, 16.05f)
        pane(rim, 15.56f, 0xff82aac0.toInt(), 4.21f, 10.95f, 11.79f, 11.65f)
        pane(rim, 15.56f, 0xffa6cbdc.toInt(), 4.21f, 15.35f, 11.79f, 16.05f)
    }

    private val thatch = ResourceLocation.withDefaultNamespace("block/hay_block_side")
    private val straw = ResourceLocation.withDefaultNamespace("block/stripped_oak_log")
    private val rim = ResourceLocation.withDefaultNamespace("block/clay")
    private val tinted = ResourceLocation.withDefaultNamespace("block/light_blue_stained_glass")
}

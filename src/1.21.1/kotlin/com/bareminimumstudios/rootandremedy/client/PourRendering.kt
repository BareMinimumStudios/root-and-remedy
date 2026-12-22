package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu

/** All distances are model pixels. The bottom of the jar and the tip of the tap share one axis. */
internal class PourRendering(
    private val pose: PoseStack, private val buffers: MultiBufferSource, private val light: Int, private val overlay: Int
) {
    val glass = Glassware(pose, buffers, light, overlay)
    private val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
    private val plain = atlas.apply(white)

    companion object {
        private val solid = Sheets.cutoutBlockSheet()
        private val linen = ResourceLocation.withDefaultNamespace("block/white_wool")
        private val cork = ResourceLocation.withDefaultNamespace("block/stripped_jungle_log")
        private val pores = ResourceLocation.withDefaultNamespace("block/granite")
        private val grain = ResourceLocation.withDefaultNamespace("block/stripped_oak_log_top")
        private val stone = ResourceLocation.withDefaultNamespace("block/calcite")
        private val metal = ResourceLocation.withDefaultNamespace("block/exposed_copper")
        private val patina = ResourceLocation.withDefaultNamespace("block/weathered_copper")
        private val white = ResourceLocation.withDefaultNamespace("block/white_concrete")
    }

    fun box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: Int,
        honey: Boolean = false, scroll: Float = 0f, taper: Float = 0f, material: ResourceLocation? = null
    ) {
        if (h <= 0f || w <= 0f || d <= 0f) return
        val vertices = buffers.getBuffer(solid)
        val side = when {
            honey -> atlas.apply(linen)
            material != null -> atlas.apply(material)
            else -> plain
        }
        fun face(i: Int, j: Int, k: Int, l: Int, nx: Float, ny: Float, nz: Float) {
            val sprite = side
            val textured = honey || material != null
            val density = when (material) {
                pores -> 4f
                metal, patina -> 2f
                cork, grain -> 2.7f
                else -> 1f
            }
            val u0 = if (textured) sprite.getU(0.19f) else sprite.u0
            val u1 = if (textured) sprite.getU(0.19f + maxOf(2f, (if (nx == 0f) w else d) * density).coerceAtMost(12f) / 16) else sprite.u1
            val v0 = if (textured) sprite.getV((1f + scroll) / 16) else sprite.v0
            val rows = if (material == pores && ny == 0f) 3f else (if (ny == 0f) h else d) * density
            val v1 = if (textured) sprite.getV((1f + scroll + rows).coerceAtMost(15.99f) / 16) else sprite.v1
            fun point(index: Int, u: Float, v: Float) {
                val inset = if (index and 2 == 0) taper else 0f
                val px = if (index and 1 == 0) x + inset else x + w - inset
                val py = if (index and 2 == 0) y else y + h
                val pz = if (index and 4 == 0) z + inset else z + d - inset
                vertices.addVertex(pose.last(), px, py, pz).setColor(color or -0x1000000).setUv(u, v)
                    .setOverlay(overlay).setLight(light).setNormal(pose.last(), nx, ny, nz)
            }
            point(i, u0, v1)
            point(j, u1, v1)
            point(k, u1, v0)
            point(l, u0, v0)
        }
        face(4, 5, 7, 6, 0f, 0f, 1f)
        face(1, 0, 2, 3, 0f, 0f, -1f)
        face(5, 1, 3, 7, 1f, 0f, 0f)
        face(0, 4, 6, 2, -1f, 0f, 0f)
        face(6, 7, 3, 2, 0f, 1f, 0f)
        face(0, 1, 5, 4, 0f, -1f, 0f)
    }

    fun stopcock(opening: Double) {
        pose.pushPose()
        // Patinated compression fittings separate the copper feed pipe from the brass spindle.
        for (joint in 0..1) {
            val z = -5.26f + joint * 3.78f
            box(-0.65f, 7.92f, z, 1.3f, 1.16f, 0.36f, 0xbad4c6, material = patina)
            box(-0.61f, 7.97f, z + 0.36f, 1.22f, 1.06f, 0.16f, 0xffde86, material = grain)
        }
        box(-0.39f, 8.89f, -4.74f, 0.16f, 0.045f, 3.26f, 0xffcf8d, material = metal)
        pose.translate(0f, 9.05f, 0f)
        pose.scale(0.73f, 0.73f, 0.73f)
        box(-0.5f, 0f, -0.5f, 1f, 0.27f, 1f, 0x684439)
        box(-0.24f, 0.27f, -0.24f, 0.48f, 0.79f, 0.48f, 0xffde96, material = metal)
        pose.mulPose(Axis.YP.rotationDegrees((opening * 90).toFloat()))
        box(-1.52f, 1.06f, -0.23f, 3.04f, 0.36f, 0.46f, 0xbfedca, material = patina)
        box(-0.32f, 1.42f, -0.32f, 0.64f, 0.18f, 0.64f, 0xffde9a, material = metal)
        box(-0.16f, 1.6f, -0.16f, 0.32f, 0.12f, 0.32f, 0xffdc8b, material = grain)
        for (end in 0..1) box(-1.61f + end * 2.72f, 0.97f, -0.31f, 0.43f, 0.54f, 0.62f, 0xddfff3, material = patina)
        pose.popPose()
    }

    fun lever(opening: Double, hive: Boolean) {
        pose.pushPose()
        pose.translate(0f, if (hive) 10.22f else 9.99f, 0f)
        box(-0.43f, -0.24f, -0.42f, 0.86f, 0.7f, 0.96f, 0x845b59, material = metal)
        box(-0.3f, -0.15f, 0.54f, 0.6f, 0.53f, 0.19f, 0xa5dbc3, material = patina)
        box(-0.18f, -0.07f, 0.73f, 0.36f, 0.37f, 0.11f, 0xffefb3, material = metal)
        pose.mulPose(Axis.ZP.rotationDegrees((if (hive) -75 * opening else 25 - 92 * opening).toFloat()))
        val length = if (hive) 1.55f else 1.98f
        box(-0.15f, 0.22f, -0.15f, 0.3f, length, 0.3f, 0xffd887, material = metal)
        box(-0.26f, length, -0.26f, 0.52f, 0.25f, 0.52f, 0xfddb91, material = grain)
        // A turned handle with a narrow brass ferrule and end pins.
        val grip = if (hive) cork else patina
        box(-0.82f, length + 0.25f, -0.28f, 1.64f, 0.55f, 0.56f, 0xffdab0, material = grip)
        for (end in 0..1) {
            box(-0.74f + end * 1.37f, length + 0.21f, -0.31f, 0.11f, 0.63f, 0.62f, 0xffdf9c, material = metal)
        }
        pose.popPose()
    }

    /** Tuck the cover over the lip only after the last drop has cleared the opening. */
    fun cover(shape: Vessel, closure: Float) {
        if (closure <= 0f) return
        val p = shape.profile
        val radius = p.last() + 0.125f
        val loose = 1 - StationMotion.ease(closure.toDouble())
        pose.pushPose()
        val offset = (loose * 2 - 1).coerceAtLeast(0.0)
        pose.translate(offset * -1.6, p[p.lastIndex - 1] + minOf(1.0, loose * 2) * 0.28, offset * 1.5)
        if (shape == Vessel.HONEY) {
            glass.cloth(shape, radius)
        } else {
            val plug = p[p.lastIndex - 4] - 0.18f
            val head = minOf(p.last() - 0.1f, plug + 0.24f)
            box(-plug, -0.25f, -plug, 2 * plug, 0.25f, 2 * plug, 0xb97d54, material = cork)
            val width = head * 2
            box(-head, 0f, -head, width, 0.15f, width, 0x99542f, material = cork)
            box(-head, 0.15f, -head, width, shape.lidHeight - 0.29f, width, 0xffc581, material = pores)
            box(-head, shape.lidHeight - 0.14f, -head, width, 0.14f, width, 0xffc788, material = grain)
            if (shape != Vessel.SALVE && offset == 0.0) {
                val neck = p[p.lastIndex - 4] + 0.045f
                box(-neck, -0.64f, -neck, neck * 2, 0.22f, neck * 2, 0x784427, material = cork)
                box(-neck * 0.55f, -0.77f, neck, 0.28f, 0.36f, 0.13f, 0xf1be7d, material = cork)
            }
        }
        pose.popPose()
    }

    fun pour(progress: Float, color: Int, nozzle: Float, vessel: Vessel) {
        val honey = vessel == Vessel.HONEY
        val fill = ((progress - 0.16f) / 0.78f).coerceIn(0f, 1f)
        val surface = glass.vessel(vessel, fill, color)
        cover(vessel, ((progress - 0.94f) / 0.06f).coerceIn(0f, 1f))
        val fall = ((progress - 0.06f) / 0.1f).coerceIn(0f, 1f)
        val end = ((progress - 0.87f) / 0.07f).coerceIn(0f, 1f)
        val base = nozzle - (nozzle - surface) * fall * fall
        val head = nozzle - (nozzle - surface) * end * end
        if (head <= base) return
        val body = when (vessel) {
            Vessel.HONEY -> 1.06f
            Vessel.SALVE -> 0.93f
            Vessel.OIL -> 0.54f
            Vessel.SPIRIT, Vessel.TINCTURE -> 0.57f
            else -> 0.69f
        }
        val pulse = sin(progress * if (honey) 29f else 18f)
        val width = body * (1 + 0.07f * pulse) * (1 - end * 0.6f)
        val length = head - base
        val taper = minOf(width * 0.18f, length * 0.028f)
        val scroll = 4.2f * (1 - progress)
        if (honey) {
            box(-width / 2, base, -width / 2, width, length, width, color, true, scroll, taper)
        } else {
            // A narrow moving reflection on a contracting jet, followed by a free last drop.
            val split = ((progress - 0.78f) / 0.15f).coerceIn(0f, 1f)
            val tail = split * (1 - split) * 0.74f * length
            val jet = length - tail
            val bottom = base + tail
            box(-width / 2, bottom, -width / 2, width, jet, width, color, scroll = scroll,
                taper = taper, material = stone)
            val glint = JarMaterial.tone(color, 235)
            val shineY = jet * (0.13f + 0.62f * (1 - progress * 3 % 1))
            val shineZ = width / 2 - taper * (1 - shineY / jet)
            box(-width * 0.22f, bottom + shineY, shineZ - 0.02f, width * 0.19f, jet * 0.18f, 0.055f, glint)
            if (tail > 0.06f) {
                val drop = minOf(tail * 0.64f, width * 0.82f)
                box(-drop / 2, base + (tail - drop) * (1 - split), -drop / 2, drop, drop, drop, glint)
            }
        }
        if (fall >= 1f) {
            val impact = (if (honey) 1.45f else body * 1.36f) * (1 + pulse * 0.13f) * (1 - end)
            box(-impact / 2, base - 0.03f, -impact / 2, impact, 0.15f, impact,
                JarMaterial.tone(color, 226), honey)
        }
    }

    /** Slide in, fill under the lip, then lift out toward the player. */
    fun bottle(age: Float, color: Int, kind: String) {
        val vessel = Vessel.forProduct(kind)
        val enter = 1 - StationMotion.ease(age / 4.0)
        val leave = StationMotion.ease((age - 24) / 4.0)
        pose.pushPose()
        pose.translate(-enter * 5 + leave * 5, enter + leave * 2, (enter + leave) * 3)
        val size = vessel.scale * (1 - enter - leave).toFloat()
        if (size > 0.01f) {
            pose.scale(size, size, size)
            pour(((age - 4) / 18f).coerceIn(0f, 1f), color, vessel.nozzle / size, vessel)
        }
        pose.popPose()
    }
}

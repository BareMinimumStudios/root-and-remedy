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
        private val cork = ResourceLocation.withDefaultNamespace("block/stripped_oak_log")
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
            val u0 = if (textured) sprite.getU(0.19f) else sprite.u0
            val u1 = if (textured) sprite.getU(0.19f + maxOf(2f, if (nx == 0f) w else d) / 16) else sprite.u1
            val v0 = if (textured) sprite.getV((1f + scroll) / 16) else sprite.v0
            val v1 = if (textured) sprite.getV((1f + scroll + if (ny == 0f) h else d) / 16) else sprite.v1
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
        pose.translate(0f, 9.05f, 0f)
        pose.scale(0.78f, 0.78f, 0.78f)
        box(-0.5f, 0f, -0.5f, 1f, 0.27f, 1f, 0x684439)
        box(-0.24f, 0.27f, -0.24f, 0.48f, 0.79f, 0.48f, 0xffbb77)
        pose.mulPose(Axis.YP.rotationDegrees((opening * 90).toFloat()))
        box(-1.52f, 1.06f, -0.32f, 3.04f, 0.43f, 0.64f, 0x478477)
        box(-0.4f, 1.49f, -0.4f, 0.8f, 0.27f, 0.8f, 0xf2a268)
        for (end in 0..1) box(-1.61f + end * 2.72f, 0.95f, -0.41f, 0.5f, 0.65f, 0.82f, 0x85b5a2)
        pose.popPose()
    }

    fun lever(opening: Double, hive: Boolean) {
        pose.pushPose()
        pose.translate(0f, if (hive) 10.22f else 9.99f, 0f)
        box(-0.53f, -0.26f, -0.5f, 1.06f, 0.76f, 1.12f, 0x4c3430)
        box(-0.23f, -0.1f, 0.62f, 0.46f, 0.43f, 0.17f, 0xffc886)
        pose.mulPose(Axis.ZP.rotationDegrees((if (hive) -75 * opening else 25 - 92 * opening).toFloat()))
        val length = if (hive) 1.55f else 1.98f
        box(-0.21f, 0.35f, -0.21f, 0.42f, length, 0.42f, if (hive) 0xc58b40 else 0x535355)
        box(-0.41f, length - 0.1f, -0.41f, 0.82f, 0.36f, 0.82f, 0xecad6b)
        if (hive) {
            box(-0.68f, length + 0.26f, -0.49f, 1.36f, 0.69f, 0.98f, 0x824729)
            box(-0.49f, length + 0.95f, -0.35f, 0.98f, 0.16f, 0.7f, 0xc1804c)
        } else {
            box(-0.48f, length + 0.26f, -0.48f, 0.96f, 1.03f, 0.96f, 0x974631)
            box(-0.38f, length + 1.29f, -0.38f, 0.76f, 0.2f, 0.76f, 0xffba75)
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
            box(-head, 0f, -head, 2 * head, shape.lidHeight, 2 * head, 0xffc898, material = cork)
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
        val pulse = sin(progress * 29f)
        val width = (if (honey) 1.06f + 0.07f * pulse else 0.75f) * (1 - end * 0.6f)
        val taper = if (honey) (head - base) * 0.03f else 0f
        box(-width / 2, base, -width / 2, width, head - base, width, color, honey, 5 * (1 - progress), taper)
        if (honey) {
            val impact = if (fall < 1f) 0.84f else (1.5f + pulse * 0.16f) * (1 - end)
            box(-impact / 2, base - 0.03f, -impact / 2, impact, 0.16f, impact, color, true)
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

package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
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
    private val pose: PoseStack, buffers: MultiBufferSource, private val light: Int, private val overlay: Int
) {
    private val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
    private val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
    private val plain = atlas.apply(white)

    companion object {
        private val white = ResourceLocation.withDefaultNamespace("block/white_concrete")
        private val amber = ResourceLocation.withDefaultNamespace("block/honey_block_side")
        private val meniscus = ResourceLocation.withDefaultNamespace("block/honey_block_top")
    }

    fun box(x: Float, y: Float, z: Float, w: Float, h: Float, d: Float, color: Int,
        honey: Boolean = false, scroll: Float = 0f, taper: Float = 0f
    ) {
        if (h <= 0f || w <= 0f || d <= 0f) return
        val side = if (honey) atlas.apply(amber) else plain
        val top = if (honey) atlas.apply(meniscus) else plain
        fun face(i: Int, j: Int, k: Int, l: Int, nx: Float, ny: Float, nz: Float) {
            val sprite = if (ny == 0f) side else top
            val u0 = if (honey) sprite.getU(0.19f) else sprite.u0
            val u1 = if (honey) sprite.getU(0.19f + maxOf(2f, if (nx == 0f) w else d) / 16) else sprite.u1
            val v0 = if (honey) sprite.getV((2f + scroll) / 16) else sprite.v0
            val v1 = if (honey) sprite.getV((2f + scroll + if (ny == 0f) h else d) / 16) else sprite.v1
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

    fun valve(rise: Float, opening: Double) {
        pose.pushPose()
        pose.translate(0f, rise, 0f)
        pose.mulPose(Axis.ZP.rotationDegrees((-opening * 68).toFloat()))
        box(-0.28f, -0.18f, -0.28f, 0.56f, 1.64f, 0.56f, 0xb47724)
        box(-0.74f, 1.46f, -0.52f, 1.48f, 0.76f, 1.04f, 0x734020)
        pose.popPose()
    }

    fun jar(progress: Float, color: Int, nozzle: Float, honey: Boolean = false) {
        val glass = 0x9fc4d7
        val rim = 0xd6eff4
        box(-2.5f, 0f, -2.5f, 5f, 0.45f, 5f, glass)
        for (i in 0..1) {
            val edge = -2.5f + i * 4.55f
            box(-2.5f, 5.05f, edge, 5f, 0.55f, 0.45f, rim)
            box(edge, 5.05f, -2.05f, 0.45f, 0.55f, 4.1f, glass)
            for (j in 0..1) {
                box(edge, 0.45f, -2.5f + j * 4.55f, 0.45f, 4.6f, 0.45f, if (i == j) glass else rim)
            }
        }
        val fill = ((progress - 0.16f) / 0.78f).coerceIn(0f, 1f)
        val surface = 0.45f + fill * 4.49f
        if (fill > 0f) {
            box(-2.05f, 0.45f, -2.05f, 4.1f, surface - 0.45f, 4.1f, color, honey)
            if (!honey) box(-2.06f, surface, -2.06f, 4.12f, 0.08f, 4.12f, (color and 0xfefefe) / 2 + 0x7f7f7f)
        }
        val fall = ((progress - 0.06f) / 0.1f).coerceIn(0f, 1f)
        val end = ((progress - 0.87f) / 0.07f).coerceIn(0f, 1f)
        val base = nozzle - (nozzle - surface) * fall * fall
        val head = nozzle - (nozzle - surface) * end * end
        if (head <= base) return
        val pulse = sin(progress * 29f)
        val width = (if (honey) 1.06f + 0.07f * pulse else 0.75f) * (1 - end * 0.6f)
        val taper = if (honey) (head - base) * 0.03f else 0f
        box(-width / 2, base, -width / 2, width, head - base, width, color, honey, 7 * (1 - progress), taper)
        if (honey) {
            val impact = if (fall < 1f) 0.84f else (1.5f + pulse * 0.16f) * (1 - end)
            box(-impact / 2, base - 0.03f, -impact / 2, impact, 0.16f, impact, color, true)
        }
    }

    /** Slide in, fill under the lip, then lift out toward the player. */
    fun bottle(age: Float, color: Int, scale: Float, nozzle: Float) {
        val enter = 1 - StationMotion.ease(age / 4.0)
        val leave = StationMotion.ease((age - 22) / 6.0)
        pose.pushPose()
        pose.translate(-enter * 5 + leave * 5, enter + leave * 2, (enter + leave) * 3)
        val size = scale * (1 - enter - leave).toFloat()
        if (size > 0.01f) {
            pose.scale(size, size, size)
            jar(((age - 4) / 18f).coerceIn(0f, 1f), color, nozzle / size)
        }
        pose.popPose()
    }
}

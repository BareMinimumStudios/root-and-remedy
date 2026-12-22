package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.abs
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu

/** Hollow stepped shell. The liquid follows the inside of each shoulder up to its free surface. */
internal class Glassware(
    private val pose: PoseStack, private val buffers: MultiBufferSource, private val light: Int, private val overlay: Int
) {
    private val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
    private val plain = atlas.apply(white)
    private val froth = atlas.apply(mineral)

    private fun band(
        y: Float, radius: Float, top: Float, end: Float, tint: Int,
        glass: Boolean = false, metal: Boolean = false
    ) {
        val vertices = buffers.getBuffer(if (glass) translucent else solid)
        val flat = y == top
        val sprite = if (metal) atlas.apply(copper) else if (glass) plain else froth
        val x = squareX
        val z = squareZ
        for (i in x.indices) {
            val next = (i + 1) % x.size
            val nx = if (flat) 0f else (x[i] + x[next]) / 2
            val nz = if (flat) 0f else (z[i] + z[next]) / 2
            val ny = if (flat) 1f else ((radius - end) / (top - y)).coerceIn(-1f, 1f)
            fun point(index: Int, r: Float, h: Float) {
                val px = x[index] * r
                val pz = z[index] * r
                val u = (8 + (if (abs(nx) > abs(nz)) pz else px) * (if (metal) 1 else 2)) / 16
                val v = ((if (metal) 14 else 8) - if (flat) pz else h) / 16
                vertices.addVertex(pose.last(), px, h, pz).setColor(if (glass) tint else tint or -0x1000000)
                    .setUv(sprite.getU(u), sprite.getV(v)).setOverlay(overlay).setLight(light)
                    .setNormal(pose.last(), nx, ny, nz)
            }
            point(i, radius, y)
            point(next, radius, y)
            point(next, end, top)
            point(i, end, top)
        }
    }

    // Refit the supplied folded cloth and woven tie to the shorter hive jar.
    fun cloth(shape: Vessel, radius: Float) {
        val sprite = atlas.apply(JarMaterial.cover)
        val vertices = buffers.getBuffer(solid)
        val tint = 0xfff4af
        val r = radius + 0.08f
        val h = shape.lidHeight
        fun point(x: Float, y: Float, z: Float, u: Float, v: Float, ny: Float, nz: Float) {
            vertices.addVertex(pose.last(), x, y, z).setColor(tint or -0x1000000)
                .setUv(sprite.getU(u / 32), sprite.getV(v / 32)).setOverlay(overlay).setLight(light)
                .setNormal(pose.last(), 0f, ny, nz)
        }
        point(-r, h, r, 0.02f, 21.02f, 1f, 0f)
        point(r, h, r, 10.98f, 21.02f, 1f, 0f)
        point(r, h, -r, 10.98f, 31.98f, 1f, 0f)
        point(-r, h, -r, 0.02f, 31.98f, 1f, 0f)
        pose.pushPose()
        for (face in 0..3) {
            point(-r, -0.2f, r, 0.02f, 11.02f, 0f, 1f)
            point(r, -0.2f, r, 10.98f, 11.02f, 0f, 1f)
            point(r, h, r, 10.98f, 13.98f, 0f, 1f)
            point(-r, h, r, 0.02f, 13.98f, 0f, 1f)
            val hem = 1.21f
            val u = if (face % 2 == 0) 12.98f else 13.02f
            val v = if (face % 2 == 0) 19.98f else 31.98f
            point(-r, -hem, r + 0.72f, u, v - 4.94f, 0.59f, 0.81f)
            point(r, -hem, r + 0.72f, u + 10.96f, v - 4.94f, 0.59f, 0.81f)
            point(r, -0.2f, r, u + 10.96f, v, 0.59f, 0.81f)
            point(-r, -0.2f, r, u, v, 0.59f, 0.81f)
            pose.mulPose(Axis.YP.rotationDegrees(90f))
        }
        pose.popPose()
    }

    fun kettleCap() {
        band(9.44f, 2.25f, 9.8f, 2.25f, 0xcd8967, metal = true)
        band(9.8f, 2.25f, 9.8f, 1.5f, 0xffedc5, metal = true)
        band(9.8f, 1.5f, 10.25f, 1.5f, 0xf7c8a2, metal = true)
        band(10.25f, 1.5f, 10.25f, 0.75f, 0xffddb8, metal = true)
        band(10.25f, 0.75f, 10.5f, 0.75f, 0x97574b, metal = true)
    }

    // Each side is split into two opaque textured rails and a transparent centre.
    private fun panel(shape: Vessel, radius: Float, low: Float, high: Float, lip: Boolean) {
        val edge = minOf(0.31f, radius * 0.35f)
        val inner = radius - edge
        val tint = JarMaterial.tint(shape)
        val sprite = atlas.apply(JarMaterial.bottle)
        val height = high - low
        for (side in 0..3) {
            val nx = (squareX[side] + squareX[(side + 1) % 4]) / 2
            val nz = (squareZ[side] + squareZ[(side + 1) % 4]) / 2
            fun strip(a: Float, b: Float, bottom: Float, top: Float, color: Int, column: Int = -1) {
                if (bottom >= top || a >= b) return
                val rail = column >= 0
                val vertices = buffers.getBuffer(if (rail) solid else translucent)
                val texture = if (rail) sprite else plain
                val u = if (rail) (column + 0.5f) / 16 else 0.5f
                val start = if (!rail) 0.5f else 0.02f / 16
                val end = if (!rail) 0.5f else 7.98f / 16
                fun point(offset: Float, y: Float, v: Float) {
                    val x = offset * nz + radius * nx
                    val z = radius * nz - offset * nx
                    vertices.addVertex(pose.last(), x, y, z).setColor(color).setUv(texture.getU(u), texture.getV(v))
                        .setOverlay(overlay).setLight(light).setNormal(pose.last(), nx, 0f, nz)
                }
                point(a, bottom, end)
                point(b, bottom, end)
                point(b, top, start)
                point(a, top, start)
            }
            strip(-radius, -inner, low, high, tint, 0)
            strip(inner, radius, low, high, tint, 5)
            val pane = if (lip) 0x96c8dce9.toInt() else 0x1bafdeff
            if (height >= 1.5f && inner >= 1f) {
                strip(-inner, -inner + edge, low, high - 3 * edge, 0x36c4eaff)
                strip(-inner, -inner + edge, high - 3 * edge, high - edge, 0x74d4f3ff)
                strip(-inner, -inner + edge, high - edge, high, 0xe5f5ffff.toInt())
                strip(-inner + edge, -inner + edge * 2, low, high - 2 * edge, pane)
                strip(-inner + edge, -inner + edge * 2, high - 2 * edge, high - edge, 0x85f5ffff.toInt())
                strip(-inner + edge, -inner + edge * 2, high - edge, high, pane)
                strip(-inner + edge * 2, inner - edge, low, high, pane)
                strip(inner - edge, inner, low, low + edge, 0x8bc5ebfb.toInt())
                strip(inner - edge, inner, low + edge, high, 0x38355776)
            } else strip(-inner, inner, low, high, pane)
        }
    }

    private fun honeyBody(radius: Float, floor: Float, top: Float, color: Int) {
        val pattern = JarMaterial.shading(atlas.apply(JarMaterial.honey))
        val vertices = buffers.getBuffer(solid)
        val step = (Vessel.HONEY.capacity - floor) / 9
        for (side in 0..3) {
            val nx = (squareX[side] + squareX[(side + 1) % 4]) / 2
            val nz = (squareZ[side] + squareZ[(side + 1) % 4]) / 2
            for (strip in pattern) {
                val y = floor + strip.row * step
                if (y >= top) break
                val upper = minOf(top, floor + (strip.row + 1) * step)
                val tint = JarMaterial.tone(color, strip.value) or -0x1000000
                fun point(column: Int, h: Float) {
                    val u = radius * (2 * column / 9f - 1)
                    vertices.addVertex(pose.last(), u * nz + radius * nx, h, radius * nz - u * nx)
                        .setColor(tint).setUv(plain.getU(0.5f), plain.getV(0.5f))
                        .setOverlay(overlay).setLight(light).setNormal(pose.last(), nx, 0f, nz)
                }
                point(strip.left, y)
                point(strip.right, y)
                point(strip.right, upper)
                point(strip.left, upper)
            }
        }
    }

    private fun liquid(bottom: Float, top: Float, width: Float, surface: Float, color: Int) {
        // A dark foot, a broken highlight at the shoulder and a bright moving meniscus.
        // UVs stay fixed to the vessel as the fill line passes through successive steps.
        val vertices = buffers.getBuffer(solid)
        val foot = 0.78f.coerceIn(bottom, top)
        val line = (surface - 0.29f).coerceIn(foot, top)
        val edge = minOf(width * 0.38f, 0.43f)
        for (side in 0..3) {
            val nx = (squareX[side] + squareX[(side + 1) % 4]) / 2
            val nz = (squareZ[side] + squareZ[(side + 1) % 4]) / 2
            fun patch(left: Float, right: Float, low: Float, high: Float, strength: Int) {
                if (high <= low || right <= left) return
                val tint = JarMaterial.tone(color, strength) or -0x1000000
                fun vertex(offset: Float, h: Float) {
                    vertices.addVertex(pose.last(), offset * nz + width * nx, h, width * nz - offset * nx)
                        .setColor(tint).setUv(froth.getU((8 + offset * 2.5f) / 16), froth.getV((15 - h * 2.5f) / 16))
                        .setOverlay(overlay).setLight(light).setNormal(pose.last(), nx, 0f, nz)
                }
                vertex(left, low)
                vertex(right, low)
                vertex(right, high)
                vertex(left, high)
            }
            patch(-width, width, bottom, foot, 147)
            patch(-width, -width + edge, foot, line, 179)
            val glint = maxOf(foot, line - edge)
            patch(-width + edge, -width + 2 * edge, foot, glint, 209)
            patch(-width + edge, -width + 2 * edge, glint, line, 235)
            patch(-width + 2 * edge, width - edge, foot, line, 207)
            patch(width - edge, width, foot, line, 164)
            patch(-width, width, line, top, 226)
        }
    }

    fun vessel(shape: Vessel, fraction: Float, color: Int): Float {
        val p = shape.profile
        val floor = 0.28f
        val surface = floor + fraction.coerceIn(0f, 1f) * (shape.capacity - floor)
        val honey = shape == Vessel.HONEY
        val wall = 0.22f
        for (i in 0 until p.size - 2 step 2) {
            val bottom = maxOf(floor, p[i])
            val top = minOf(surface, p[i + 2])
            if (top <= bottom) break
            val width = p[i + 1] - wall
            if (honey) honeyBody(width, bottom, top, color) else liquid(bottom, top, width, surface, color)
            val next = if (surface <= top) 0f else p[i + 3] - wall
            if (next != width) band(top, width, top, next, JarMaterial.tone(color, 224))
        }
        band(0f, p[1], floor, p[1], JarMaterial.tone(JarMaterial.tint(shape), 149))
        band(floor, p[1], floor, 0f, 0x6fbcd9e9, true)
        for (i in 0 until p.size - 2 step 2) {
            val rim = i == p.size - 4
            panel(shape, p[i + 1], maxOf(floor, p[i]), p[i + 2], rim)
            if (!rim) band(p[i + 2], p[i + 1], p[i + 2], p[i + 3], 0x80c4e1eb.toInt(), true)
        }
        val mouth = p[p.lastIndex - 1]
        val throat = p[p.lastIndex - 4] - 0.14f
        band(mouth, p.last(), mouth, throat, 0xbfd5e2e8.toInt(), true)
        band(mouth, throat, p[p.lastIndex - 3], throat, 0x76a7c4d4, true)
        return surface
    }

    /** Model space +Y follows the tube axis. The bore remains visible between plugs of distillate. */
    fun tube(length: Float, radius: Float, color: Int, from: Float, to: Float) {
        val bore = radius * 0.58f
        if (to > from) {
            band(from, bore, to, bore, color)
            band(to, bore, to, 0f, color)
        }
        panel(Vessel.RECEIVER, radius, 0f, length, false)
        band(length, radius, length, bore, 0x88c5edf8.toInt(), true)
    }

    companion object {
        private val squareX = floatArrayOf(-1f, 1f, 1f, -1f)
        private val squareZ = floatArrayOf(1f, 1f, -1f, -1f)
        private val solid = Sheets.cutoutBlockSheet()
        private val copper = ResourceLocation.withDefaultNamespace("block/copper_block")
        private val mineral = ResourceLocation.withDefaultNamespace("block/calcite")
        private val white = ResourceLocation.withDefaultNamespace("block/white_concrete")
        private val translucent = Sheets.translucentCullBlockSheet()
    }
}

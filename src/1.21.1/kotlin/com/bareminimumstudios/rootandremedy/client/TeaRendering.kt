package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.TablePour
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.remedyId
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import kotlin.math.min
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu

// Item override values are multiples of 1/32, exactly representable on both loaders.
internal enum class Garnish(sprite: String?) {
    PLAIN(null), LEAF("sprig"), FLOWER("flower"), BERRY("berry"), MINT("mint"), GREEN("green"),
    LAVENDER("lavender"), CHAMOMILE("chamomile"), GINGER("ginger"), BLACK("black"), OOLONG("oolong"),
    NETTLE("nettle"), LEMON("lemon"), VALERIAN("valerian"), MATE("mate"), HIBISCUS("hibiscus"), ROOIBOS("rooibos");

    val pitcher = sprite?.let { remedyId("item/tea_$it") }
    val cup = sprite?.let { remedyId("item/tea_floating/$it") }
    val predicate get() = (ordinal + 1) / 32f

    companion object {
        private val blends = mapOf(
            "meadow_calm" to LAVENDER, "mint_stride" to MINT, "ginger_focus" to LEAF,
            "herbal_blend" to LEAF, "berry_blend" to BERRY, "honey_blend" to FLOWER, "mint" to MINT,
            "green_tea" to GREEN, "green_leaf" to GREEN, "lavender" to LAVENDER,
            "chamomile" to CHAMOMILE, "ginger" to GINGER, "black_tea" to BLACK,
            "oolong" to OOLONG, "nettle" to NETTLE, "lemon_balm" to LEMON, "valerian" to VALERIAN,
            "yerba_mate" to MATE, "hibiscus" to HIBISCUS, "rooibos" to ROOIBOS
        ).mapKeys { remedyId(it.key) }

        fun of(recipe: ResourceLocation) = blends[recipe] ?: PLAIN
    }
}

internal class TeaRendering(
    private val pose: PoseStack, private val buffers: MultiBufferSource, private val light: Int, private val overlay: Int
) {
    private val atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
    private val liquid = atlas.apply(infusion)

    private fun point(
        vertices: VertexConsumer, sprite: TextureAtlasSprite, x: Float, y: Float, z: Float,
        u: Float, v: Float, color: Int, up: Boolean = false
    ) {
        vertices.addVertex(pose.last(), x, y, z).setColor(color).setUv(sprite.getU(u / 16f), sprite.getV(v / 16f))
            .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, if (up) 1f else 0f, if (up) 0f else 1f)
    }

    // Paint one continuous surface across the mouth. Clip the kettle at its floor when tipped.
    fun surface(y: Float, radius: Float, color: Int, slope: Float = 0f, corner: Float = 0f, ripple: Float = 0f) {
        val vertices = buffers.getBuffer(solid)
        val start = 8f - radius
        val end = if (slope > 0) min(8f + radius, start + (y - 2.01f) / slope) else 8f + radius
        val tint = Vessel.tone(color, 215) or -0x1000000
        fun edge(x: Float, z: Float) {
            val scale = if (radius < 2f) 1f else 7.9f / radius
            val u = 8 + (x - 8) * scale
            val v = 8 + (z - 8) * scale
            point(vertices, liquid, x, y - (x - start) * slope, z, u, v, tint, true)
        }
        fun row(front: Float, back: Float, inset: Float, rearInset: Float = inset) {
            val left = start + inset
            val right = min(end, 8 + radius - inset)
            if (right <= left) return
            edge(left, front)
            edge(right, front)
            edge(min(end, 8 + radius - rearInset), back)
            edge(start + rearInset, back)
        }
        row(8 + radius - corner, start + corner, 0f)
        if (corner > 0f) {
            val innerInset = if (radius < 2f) 0f else corner
            row(8 + radius, 8 + radius - corner, corner, innerInset)
            row(start + corner, start, innerInset, corner)
        }
        if (ripple > 0f && ripple < 1f) {
            val size = radius * (0.1f + 0.66f * ripple)
            val shine = Vessel.tone(color, 207 + (17 * sin(ripple * 3.14159f)).toInt()) or -0x1000000
            val shadow = Vessel.tone(color, 186) or -0x1000000
            for (i in 0..7) {
                fun arc(j: Int, r: Float) {
                    point(vertices, liquid, 8 + ringX[j] * r, y + 0.014f, 8 + ringZ[j] * r,
                        7f, 7f, if (i % 4 < 2) shine else shadow, true)
                }
                arc(i, size)
                arc(i + 1, size)
                arc(i + 1, size * 0.82f)
                arc(i, size * 0.82f)
            }
        }
    }

    // The low side of the cutting touches the tea. The leafy tips lean across the lip.
    private fun cutting(sprite: TextureAtlasSprite, amount: Float, pouring: Boolean, tumbler: Boolean) {
        val back = if (pouring) 1f else -1f
        pose.pushPose()
        pose.translate(9f, if (tumbler) 5.04f else 3.31f, 8f + back * 0.88f)
        pose.mulPose(Axis.XP.rotationDegrees(back * 69f))
        pose.mulPose(Axis.ZP.rotationDegrees(16f))
        val vertices = buffers.getBuffer(solid)
        val pixel = 0.36f * amount
        for (side in 0..1) {
            val sign = if (side == 0) 1f else -1f
            fun leaf(u: Float, v: Float) {
                point(vertices, sprite, (u - 3f) * pixel * sign, (3f - v) * pixel, 0f,
                    6f + u.coerceIn(0.01f, 5.99f), 2f + v.coerceIn(0.01f, 4.99f), -1)
            }
            val first = if (side == 0) 0f else 6f
            val last = 6f - first
            leaf(first, 5f)
            leaf(last, 5f)
            leaf(last, 0f)
            leaf(first, 0f)
            pose.mulPose(Axis.YP.rotationDegrees(180f))
        }
        pose.popPose()
    }

    fun tumbler(color: Int, recipe: ResourceLocation?, fill: Float = 1f) {
        glass(if (recipe == null) 0f else 0.48f + 4.12f * fill, color, small = true)
        if (recipe == null || fill <= 0.78f) return
        Garnish.of(recipe).cup?.let { cutting(atlas.apply(it), (fill - 0.78f) / 0.22f, pouring = false, tumbler = true) }
    }

    fun serving(y: Float, jug: Boolean, color: Int, recipe: ResourceLocation?, fill: Float = 1f, pouring: Boolean = false,
                tilt: Float = 0f, tall: Boolean = false) {
        if (jug) glass(y, color, tilt = tilt, tall = tall)
        if (fill <= 0f) return
        if (!jug) surface(y, 1.51f, color,
            ripple = if (fill < 1f) (fill * 2) % 1f else 0f)
        if (fill <= 0.78f || recipe == null) return
        val garnish = Garnish.of(recipe)
        val sprig = if (jug) garnish.pitcher else garnish.cup
        val sprite = atlas.apply(sprig ?: return)
        val amount = ((fill - 0.78f) / 0.22f).coerceIn(0f, 1f)
        if (!jug) return cutting(sprite, amount, pouring, tumbler = false)
        val vertices = buffers.getBuffer(solid)
        val back = if (pouring) 1f else -1f
        pose.pushPose()
        pose.translate(if (pouring) 9.1f else 7.45f, if (tall) TablePour.HEIGHT else 6f, 8f + back * (if (tall) 3.35f else 2.38f))
        pose.mulPose(Axis.YP.rotationDegrees(-12f))
        pose.mulPose(Axis.XP.rotationDegrees(back * 18f))
        val pixel = 0.46f * amount
        for (side in 0..1) {
            val direction = if (side == 0) 1f else -1f
            fun leaf(u: Float, v: Float) {
                point(vertices, sprite, (u - 3.5f) * pixel * direction, (4f - v) * pixel - 0.04f, 0f,
                    u.coerceIn(0.01f, 5.99f), v.coerceIn(0.01f, 3.99f), -1)
            }
            val first = if (side == 0) 0f else 6f
            val last = 6f - first
            leaf(first, 4f)
            leaf(last, 4f)
            leaf(last, 0f)
            leaf(first, 0f)
            pose.mulPose(Axis.YP.rotationDegrees(180f))
        }
        pose.popPose()
    }

    // A single cutout per side, painted at the same pixel scale as the handle.
    private fun glass(y: Float, color: Int, small: Boolean = false, tilt: Float = 0f, tall: Boolean = false) {
        val sprite = atlas.apply(if (tall) pitcher else glassware)
        val vertices = buffers.getBuffer(solid)
        val radius = if (tall) 4f else if (small) 2f else 3f
        val bottom = if (small) 0.48f else 1f
        val lip = if (tall) TablePour.HEIGHT else if (small) 5f else 6f
        val startU = if (small || tall) 0f else 4f
        val endU = startU + 2 * radius
        val rimWidth = if (small) 0.30f else 0.40f
        val inner = radius - rimWidth
        val band = lip - rimWidth
        val foot = radius - if (small) 0.25f else 0.38f
        val shoulder = radius + (foot - radius) * rimWidth / (lip - bottom)
        fun vertex(x: Float, h: Float, z: Float, u: Float, v: Float, tint: Int = -1, up: Boolean = false) {
            point(vertices, sprite, 8 + x, h, 8 + z, u, v, tint, up)
        }
        // Keep the one-pixel highlight on a thin lip, separate from the broad glass faces.
        for (side in 0..3) {
            pose.pushPose()
            pose.translate(8f, 0f, 8f)
            pose.mulPose(Axis.YP.rotationDegrees(side * 90f))
            pose.translate(-8f, 0f, -8f)
            vertex(-radius, lip, radius, startU, 0f, up = true)
            vertex(radius, lip, radius, endU, 0f, up = true)
            vertex(inner, lip, inner, endU, 0.98f, up = true)
            vertex(-inner, lip, inner, startU, 0.98f, up = true)
            fun pane(sign: Float) {
                val u = if (sign < 0) startU else endU
                val other = if (sign < 0) endU else startU
                fun section(low: Float, a: Float, v0: Float, high: Float, b: Float, v1: Float) {
                    vertex(sign * a, low, a, u, v0)
                    vertex(-sign * a, low, a, other, v0)
                    vertex(-sign * b, high, b, other, v1)
                    vertex(sign * b, high, b, u, v1)
                }
                section(bottom, foot, if (tall) 11f else 5f, band, shoulder, 1f)
                section(band, shoulder, 1f, lip, radius, 0f)
            }
            pane(-1f)
            pane(1f)
            pose.popPose()
        }
        if (y <= bottom) return
        val r = if (tall) TablePour.INNER_RADIUS else foot - 0.02f
        val fill = min(y, lip - 0.32f)
        // At the spout the trailing edge retreats as the pitcher empties.
        val left = fill + (lip - 0.04f - fill) * tilt
        val right = maxOf(bottom, 2 * fill - left)
        val end = -r + 2 * r * min(1f, 2 * (fill - bottom) / (left - bottom))
        val paint = atlas.apply(teaLiquid)
        val tea = Vessel.tone(color, 210) or -0x1000000
        val shade = Vessel.tone(color, 174) or -0x1000000
        fun wall(x: Float, z: Float, a: Float, next: Float, back: Float, b: Float) {
            val width = 2 * radius
            fun edge(dx: Float, dz: Float, height: Float, u: Float, tint: Int) {
                point(vertices, paint, 8 + dx, height, 8 + dz, u, 16f - (height - bottom), tint)
            }
            edge(x, z, bottom, 0f, shade)
            edge(next, back, bottom, width, shade)
            edge(next, back, b, width, tea)
            edge(x, z, a, 0f, tea)
        }
        wall(-r, r, left, end, r, right)
        wall(end, r, right, end, -r, right)
        wall(end, -r, right, -r, -r, left)
        wall(-r, -r, left, -r, r, left)
        val surface = Vessel.tone(color, 211) or -0x1000000
        fun top(x: Float, h: Float, z: Float, u: Float, v: Float) {
            point(vertices, paint, 8 + x, h, 8 + z, u, v, surface, true)
        }
        top(-r, left, r, 8f, 8f)
        top(end, right, r, 16f, 8f)
        top(end, right, -r, 16f, 0f)
        top(-r, left, -r, 8f, 0f)
        if (tall && tilt > 0.96f) {
            // Carry the tea from the inner pane to the stream over the narrow spout.
            val reach = (8 - r - TablePour.SPOUT) * ((tilt - 0.96f) / 0.04f)
            top(-r - reach, left + 0.06f, 0.35f, 10f, 4f)
            top(-r, left + 0.06f, 0.55f, 12f, 4f)
            top(-r, left + 0.06f, -0.55f, 12f, 3f)
            top(-r - reach, left + 0.06f, -0.35f, 10f, 3f)
        }
    }

    // A moving head and tail follow the same arc. Flow narrows as the stream accelerates.
    fun stream(x: Float, y: Float, targetX: Float, bottom: Float, age: Float, duration: Float,
               color: Int, width: Float, targetZ: Float = 8f) {
        if (age <= 0 || age >= duration + FLIGHT || y <= bottom) return
        val first = ((age - duration) / FLIGHT).coerceAtLeast(0f)
        val last = (age / FLIGHT).coerceAtMost(1f)
        val vertices = buffers.getBuffer(solid)
        val tint = Vessel.tone(color, 216) or -0x1000000
        for (step in 0 until 6) {
            val a = maxOf(first, step / 6f)
            val b = minOf(last, (step + 1) / 6f)
            if (b <= a) continue
            fun vertex(t: Float, side: Int) {
                val time = age - t * FLIGHT
                val radius = width * (1 - t * 0.32f) * minOf(1f, time, duration - time).coerceAtLeast(0.08f)
                val dx = if (side == 0 || side == 3) -radius else radius
                val dz = if (side < 2) radius else -radius
                val u = if (side == 0 || side == 3) 2f else 10f
                point(vertices, liquid, x + (targetX - x) * t + dx, y - (y - bottom) * (0.22f * t + 0.78f * t * t),
                    8f + (targetZ - 8f) * t + dz, u, 1f + 9f * t + 4 * ((duration + 3 - age) % 1f), tint)
            }
            for (side in 0..3) {
                val next = (side + 1) % 4
                vertex(b, side)
                vertex(b, next)
                vertex(a, next)
                vertex(a, side)
            }
        }
    }

    companion object {
        private val pitcher = remedyId("block/teaware/pitcher")
        private val teaLiquid = remedyId("block/teaware/tea_liquid")
        private val glassware = remedyId("block/teaware/tea_glass")
        const val FLIGHT = TablePour.FLIGHT
        private val solid = Sheets.cutoutBlockSheet()
        private val infusion = remedyId("block/teaware/infusion")
        private val ringX = floatArrayOf(1f, 0.707f, 0f, -0.707f, -1f, -0.707f, 0f, 0.707f, 1f)
        private val ringZ = floatArrayOf(0f, -0.707f, -1f, -0.707f, 0f, 0.707f, 1f, 0.707f, 0f)
    }
}

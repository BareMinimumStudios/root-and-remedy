package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

class CauldronRenderer(private val stirrer: () -> BakedModel) : BlockEntityRenderer<BrewingCauldron> {
    private var tool = ItemStack.EMPTY

    override fun render(
        pot: BrewingCauldron, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val level = pot.level ?: return
        val game = Minecraft.getInstance()
        val age = level.gameTime - pot.lastStir + partial.toDouble()
        val hand = HandMotion.of(pot)
        val turn = if (hand != null) -hand.turn else StationMotion.turn(age) +
            StationMotion.turn(level.gameTime - pot.previousStir + partial.toDouble()) +
            StationMotion.turn(level.gameTime - pot.earlierStir + partial.toDouble())
        val force = hand?.speed ?: sin(PI * (age / 12).coerceIn(0.0, 1.0))
        val pour = level.gameTime - pot.pourAt + partial
        val drain = StationMotion.ease((pour - 5) / 16.0).toFloat()
        if (pot.filled || pour in 0f..21f) {
            val height = if (pot.filled) 0.53f + 0.055f * pot.fill else 0.585f - drain * 0.27f
            val color = if (pot.filled) pot.color else pot.pourColor
            val time = (level.gameTime - pot.addedAt + partial.toDouble()).coerceAtLeast(0.0)
            val splash = sin(PI * ((time - 7) / 7).coerceIn(0.0, 1.0))
            surface(pose, buffers, light, overlay, color, height, force, turn, time, splash)
            if (pot.active && (time > 25 || force > 0.0)) {
                // Foam travels with the paddle, then drifts as its wake settles.
                val foam = (pot.color and 0xfefefe) / 2 + 0x7f7f7f
                for (i in 0..8) {
                    val phase = (time + i * 11) % 33 / 33
                    val orbit = 0.10 + (i * 7 % 9) * 0.021
                    val angle = i * 2.4 - turn + time * 0.026
                    val x = (0.5 + orbit * cos(angle)).toFloat()
                    val z = (0.5 + orbit * sin(angle)).toFloat()
                    val y = waterline(x, z) + 0.007f
                    val r = (sin(phase * PI) * (0.009 + force * 0.009)).toFloat()
                    foamPatch(pose, buffers, light, overlay, foam, y, x - r, z - r, x + r, z + r)
                }
            }
            if (pot.active && !pot.ingredient.isEmpty && time < 72) {
                val flight = (time / 8).coerceAtMost(1.0)
                val sink = StationMotion.ease((time - 30) / 42)
                val angle = 1.4 - turn + time * 0.022
                val radius = 0.16 + force * 0.04
                val lift = 0.29 * (1 - flight) + 0.21 * sin(flight * PI) - splash * 0.045
                val scale = (0.28 - sink * 0.16).toFloat()
                pose.pushPose()
                pose.translate(cos(angle) * radius + 0.5, height + lift + 0.024 - sink * 0.08,
                    sin(angle) * radius + 0.5 + 0.38 * (1 - flight))
                pose.mulPose(Axis.YP.rotation((turn + time * 0.05).toFloat()))
                pose.mulPose(Axis.XP.rotationDegrees((78 * flight + 10 * sin(time * 0.36)).toFloat()))
                pose.scale(scale, scale, scale)
                game.itemRenderer.renderStatic(pot.ingredient, ItemDisplayContext.FIXED, light, overlay,
                    pose, buffers, level, 0)
                pose.popPose()
            }
        }
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        val tap = PourRendering(pose, buffers, light, overlay)
        hearth(pot, partial, pose, tap)
        pose.translate(4f, 0f, 19.5f)
        if (pour in 0f..28f) tap.bottle(pour, pot.pourColor, pot.pourKind)
        tap.lever(StationMotion.ease(pour / 5.0) - StationMotion.ease((pour - 19) / 5.0), false)
        pose.popPose()
        if (tool.isEmpty) tool = ItemStack(pot.blockState.block)
        pose.pushPose()
        // Anchor the kit's angled blade at its submerged tip, in model space.
        val x = hand?.x ?: (0.19 * cos(turn))
        val z = hand?.z ?: (-0.19 * sin(turn))
        pose.translate(0.5 + x, 0.39 + force * 0.025 * sin(turn * 2), 0.5 + z)
        // A steady grip above the pot lets the blade sweep without spinning the handle.
        pose.mulPose(Axis.XP.rotationDegrees((-z * 46 + force * sin(turn) * 3).toFloat()))
        pose.mulPose(Axis.ZP.rotationDegrees((12 + x * 54).toFloat()))
        pose.translate(-0.102, 0.183, 0.3125)
        game.itemRenderer.render(tool, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, stirrer())
        pose.popPose()
    }

    // Reuse one grid per renderer. All cells share their corner heights and UVs.
    private val ripples = FloatArray(81)
    private val water = ResourceLocation.withDefaultNamespace("block/water_still")

    private fun surface(
        pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int, color: Int,
        height: Float, force: Double, turn: Double, time: Double, splash: Double
    ) {
        val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(water)
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        val phase = -turn - 0.64
        val dx = cos(phase)
        val dz = sin(phase)
        val lean = force * 0.034
        val shock = splash * 0.023
        for (j in 0..8) for (i in 0..8) {
            val x = (i - 4) * 0.25
            val z = (j - 4) * 0.25
            val r2 = x * x + z * z
            val wake = (x * dx + z * dz) * (0.7 + 0.32 * sin(5 * r2 - time * 0.42))
            val ring = shock * cos(7 * r2 - time)
            ripples[j * 9 + i] = (height + lean * (wake + 0.45 * (r2 - 0.6)) + ring).toFloat()
        }
        fun point(i: Int, j: Int) {
            val y = ripples[j * 9 + i]
            val shade = (205 + ((y - height) * 680).toInt() - if (i == 0 || j == 0) 22 else 0).coerceIn(155, 231)
            vertices.addVertex(pose.last(), 0.125f + i * 0.09375f, y, 0.125f + j * 0.09375f)
                .setColor(JarMaterial.tone(color, shade) or -0x1000000)
                .setUv(sprite.getU(0.001f + i * 0.12475f), sprite.getV(0.001f + j * 0.12475f))
                .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 1f, 0f)
        }
        for (j in 0..7) for (i in 0..7) {
            point(i, j)
            point(i, j + 1)
            point(i + 1, j + 1)
            point(i + 1, j)
        }
    }

    private fun waterline(x: Float, z: Float): Float {
        val u = ((x - 0.125f) / 0.09375f).coerceIn(0f, 8f)
        val v = ((z - 0.125f) / 0.09375f).coerceIn(0f, 8f)
        val i = u.toInt().coerceAtMost(7)
        val j = v.toInt().coerceAtMost(7)
        fun row(index: Int) = ripples[index] + (ripples[index + 1] - ripples[index]) * (u - i)
        val index = j * 9 + i
        return row(index) + (row(index + 9) - row(index)) * (v - j)
    }

    private fun foamPatch(
        pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int, color: Int,
        height: Float, west: Float, north: Float, east: Float, south: Float
    ) {
        val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(water)
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        fun corner(x: Float, z: Float, u: Float, v: Float) {
            vertices.addVertex(pose.last(), x, height, z).setColor(color or -0x1000000)
                .setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 1f, 0f)
        }
        corner(west, north, sprite.u0, sprite.v0)
        corner(west, south, sprite.u0, sprite.v1)
        corner(east, south, sprite.u1, sprite.v1)
        corner(east, north, sprite.u1, sprite.v0)
    }

    /** The front grate and hinged bellows share the space between the cauldron feet. */
    private fun hearth(pot: BrewingCauldron, partial: Float, pose: PoseStack, tap: PourRendering) {
        val now = pot.level?.gameTime ?: return
        val age = (now - pot.lastFireChange + partial).coerceAtLeast(0f)
        val press = if (pot.pumped && age < 8) sin(PI * age / 8).toFloat() else 0f
        val lit = pot.burning
        val fuel = pot.fuel > 0
        tap.box(5f, 0f, 12f, 6f, 0.55f, 4.8f, 0x473534)
        tap.box(5f, 0.55f, 15.7f, 6f, 2.41f, 0.6f, 0x251b1b)
        for (i in 0..4) {
            val height = if (lit) 0.55f + 0.15f * pot.fire + press * 0.35f +
                0.25f * sin((now % 320 + partial) * 0.58f + i * 2.3f) else 0.48f
            val tint = if (!fuel) 0x392926 else if (!lit) 0x603d2c else if (i % 2 == 1) 0xff852f else 0xe84d1c
            val x = 5.3f + i * 1.09f
            tap.box(x, 0.58f, 16.3f, 1f, height, 0.19f, tint)
            if (lit) tap.box(x + 0.24f, 0.63f, 16.49f, 0.48f, height * 0.65f, 0.08f, 0xffdf72)
            tap.box(x - 0.13f, 0.47f, 16.57f, 0.23f, 2.12f, 0.29f, 0x514747)
        }
        tap.box(5f, 2.49f, 16.4f, 6f, 0.5f, 0.52f, 0x6d5045)
        tap.box(5f, 0.45f, 16.4f, 6f, 0.35f, 0.52f, 0x82604b)
        // The upper board pivots at the air inlet. Each fold opens a little further from that hinge.
        pose.pushPose()
        pose.translate(12.9f, 0.4f, 16.1f)
        tap.box(-2.2f, 0.48f, -0.3f, 2.25f, 0.8f, 1.1f, 0x95735a, material = copper)
        tap.box(-1.64f, 0f, 0f, 3.28f, 0.45f, 4.75f, 0xb8875e, material = oak)
        val angle = 23f - press * 17f
        for (fold in 0..4) {
            pose.pushPose()
            pose.translate(0f, 0.35f + fold * 0.04f, 0f)
            pose.mulPose(Axis.XP.rotationDegrees(-angle * (fold + 0.5f) / 5))
            val w = if (fold % 2 == 0) 1.48f else 1.39f
            tap.box(-w, 0f, 0.2f, w * 2, 0.52f, 4.23f, if (fold % 2 == 0) 0xa05d46 else 0x542f28,
                material = hide)
            pose.popPose()
        }
        pose.translate(0f, 0.94f, 0f)
        pose.mulPose(Axis.XP.rotationDegrees(-angle))
        tap.box(-1.64f, 0f, 0f, 3.28f, 0.5f, 4.75f, 0xf2cb94, material = oak)
        tap.box(-1.73f, -0.03f, 0.32f, 3.46f, 0.64f, 0.54f, 0xffce98, material = copper)
        tap.box(-0.56f, 0.04f, 4.75f, 1.12f, 0.44f, 1.29f, 0xc58566, material = oak)
        pose.popPose()
    }

    private val oak = ResourceLocation.withDefaultNamespace("block/stripped_oak_log")
    private val hide = ResourceLocation.withDefaultNamespace("block/terracotta")
    private val copper = ResourceLocation.withDefaultNamespace("block/copper_block")
}

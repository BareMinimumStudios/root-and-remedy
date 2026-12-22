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
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.BakedModel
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
            val wave = (force * 0.02 + splash * 0.014)
            liquidSurface(pose, buffers, light, overlay, color, height, 0.125f, 0.125f, 0.875f, 0.875f,
                (wave * cos(turn)).toFloat(), (wave * sin(turn)).toFloat())
            if (pot.active && (time > 25 || force > 0.0)) {
                // Foam travels with the paddle, then drifts as its wake settles.
                val foam = (pot.color and 0xfefefe) / 2 + 0x7f7f7f
                for (i in 0..8) {
                    val phase = (time + i * 11) % 33 / 33
                    val orbit = 0.10 + (i * 7 % 9) * 0.021
                    val angle = i * 2.4 - turn + time * 0.026
                    val x = (0.5 + orbit * cos(angle)).toFloat()
                    val z = (0.5 + orbit * sin(angle)).toFloat()
                    val y = height + 0.006f + (wave * orbit * cos(angle - turn) / 0.375).toFloat()
                    val r = (sin(phase * PI) * (0.009 + force * 0.009)).toFloat()
                    liquidSurface(pose, buffers, light, overlay, foam, y, x - r, z - r, x + r, z + r)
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
}

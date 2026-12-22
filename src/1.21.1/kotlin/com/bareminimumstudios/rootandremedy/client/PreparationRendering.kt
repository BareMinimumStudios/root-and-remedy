package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

object PreparationRendering {
    val bellowsBase = remedyId("block/bellows_base")
    val bellowsTop = remedyId("block/bellows_top")
    val pestle = remedyId("block/pestle")
    val stirrer = remedyId("block/stirrer")

    fun tooltip(stack: ItemStack, lines: MutableList<Component>) {
        stack.get(RemedyComponents.coating)?.let { oil ->
            val effect = Component.translatable(oil.effect.toLanguageKey("effect"))
            lines.add(Component.translatable("tooltip.rootandremedy.coating", effect, oil.charges)
                .withStyle(ChatFormatting.GOLD))
        }
        if (stack.get(RemedyComponents.dried) == true) {
            lines.add(Component.translatable("tooltip.rootandremedy.dried").withStyle(ChatFormatting.GOLD))
        }
        stack.get(RemedyComponents.ground)?.let { grind ->
            val grade = Component.translatable("grind.rootandremedy.${grind.consistency.ordinal}")
            lines.add(Component.translatable("tooltip.rootandremedy.ground", grade, grind.accuracy)
                .withStyle(ChatFormatting.GRAY))
        }
    }
}

class MortarRenderer(private val pestle: () -> BakedModel) : BlockEntityRenderer<Mortar> {
    private var tool = ItemStack.EMPTY
    private val samples = WeakHashMap<TextureAtlasSprite, List<Pair<Float, Float>>>()

    // Keep only opaque texels from this ingredient, including resource pack replacements.
    private fun samples(sprite: TextureAtlasSprite) = samples.getOrPut(sprite) {
        val image = sprite.contents()
        buildList {
            for (y in 0..15) for (x in 0..15) {
                val u = (x + 0.5f) / 16
                val v = (y + 0.5f) / 16
                if (!image.isTransparent(0, (u * image.width()).toInt(), (v * image.height()).toInt())) {
                    add(sprite.getU(u) to sprite.getV(v))
                }
            }
            if (isEmpty()) add(sprite.getU(0.5f) to sprite.getV(0.5f))
        }
    }

    override fun render(
        mortar: Mortar, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val game = Minecraft.getInstance()
        val level = mortar.level ?: return
        pose.pushPose()
        pose.translate(0.1, 0.0, 0.1)
        pose.scale(0.8f, 0.8f, 0.8f)
        val age = level.gameTime - mortar.lastStroke + partial.toDouble()
        val loaded = !mortar[0].isEmpty
        val strokes = mortar.grind.turns
        val dropping = loaded && strokes == 0
        val travel = StationMotion.ease(age / 4.0)
        val hand = HandMotion.of(mortar)
        val angle = if (strokes == 0) -0.75 else
            StationMotion.sweep(mortar.previousSector, mortar.grind.sector, age / 4.0)
        val pressureAge = level.gameTime - mortar.judgmentAt + partial.toDouble()
        val press = if (mortar.hitCue) sin(PI * (pressureAge / 8.0).coerceIn(0.0, 1.0)) else 0.0
        val drop = if (dropping) 1 - StationMotion.ease(age / 11.0) else 0.0
        val contact = strokes > 0 && age >= 2.5
        val xTip = hand?.x ?: (cos(angle) * 0.16)
        val zTip = hand?.z ?: (sin(angle) * 0.16)
        if (loaded) {
            val hits = if (contact) strokes else (strokes - 1).coerceAtLeast(0)
            val fineness = (hits.toDouble() / (3 * mortar.strokesPerStage)).coerceAtMost(1.0)
            if (hits == 0) {
                pose.pushPose()
                pose.translate(0.5 - drop * 0.31, 0.274 + drop * 0.67, 0.5 + drop * 0.45)
                pose.mulPose(Axis.XP.rotationDegrees((90 - 25 * drop).toFloat()))
                pose.mulPose(Axis.ZP.rotation((drop * 1.7).toFloat()))
                pose.scale(0.49f, 0.49f, 0.49f)
                game.itemRenderer.renderStatic(mortar[0], ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0)
                pose.popPose()
            } else {
                val sprite = game.itemRenderer.getModel(mortar[0], level, null, 0).particleIcon
                val colors = samples(sprite)
                val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
                val hop = if (contact) sin(PI * ((age - 2.5) / 4).coerceIn(0.0, 1.0)) else 0.0
                val rotation = hand?.turn?.times(0.12) ?: ((strokes - 1 + travel) * 0.36 * mortar.grind.direction)
                val bits = 12 + (106 * fineness).toInt()
                val radius = (0.039 - 0.024 * fineness).toFloat()
                for (i in 0 until bits) {
                    val spin = i * 2.4 + sin(i * 7.1) * 0.19 + rotation
                    val spread = (0.195 + hop * 0.04) * sqrt((i + 0.3) / bits)
                    val dx = spread * cos(spin) - xTip
                    val dz = spread * sin(spin) - zTip
                    val near = (1 - (dx * dx + dz * dz) / 0.032).coerceIn(0.0, 1.0)
                    val push = near * (0.53 + press * 0.38)
                    val x = (0.5 + xTip + dx * (1 + push)).toFloat()
                    val z = (0.5 + zTip + dz * (1 + push)).toFloat()
                    val y = (0.256 + i * 0.0002 + near * hop * (0.025 + i % 3 * 0.021)).toFloat()
                    val (u, v) = colors[(i * 17 + i / 3) % colors.size]
                    val a = radius * cos(spin).toFloat()
                    val b = radius * sin(spin).toFloat()
                    fun corner(dx: Float, dz: Float) {
                        vertices.addVertex(pose.last(), x + dx, y, z + dz).setColor(-1).setUv(u, v)
                            .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0f, 1f, 0f)
                    }
                    corner(-a + b, -b - a)
                    corner(-a - b, -b + a)
                    corner(a - b, b + a)
                    corner(a + b, b - a)
                }
            }
        }
        if (tool.isEmpty) tool = ItemStack(mortar.blockState.block)
        val grip = hand?.grip ?: 0.0
        val leanX = (hand?.lagX ?: 0.0).coerceIn(-0.07, 0.07)
        val leanZ = (hand?.lagZ ?: 0.0).coerceIn(-0.07, 0.07)
        pose.pushPose()
        pose.translate(0.5 + xTip, 0.291 - grip * 0.017 - press * 0.021, 0.5 + zTip)
        pose.mulPose(Axis.XP.rotationDegrees((-zTip * 34 + leanZ * 116).toFloat()))
        pose.mulPose(Axis.ZP.rotationDegrees((-13 + xTip * 41 - leanX * 116 + 6 * press).toFloat()))
        pose.mulPose(Axis.YP.rotation(((hand?.turn ?: 0.0) * -0.32).toFloat()))
        pose.translate(0.0, 0.5, 0.0)
        game.itemRenderer.render(tool, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, pestle())
        pose.popPose()
        pose.popPose()
    }
}

class RackRenderer : BlockEntityRenderer<DryingRack> {
    override fun render(
        rack: DryingRack, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val now = rack.level?.gameTime ?: return
        val ties = PourRendering(pose, buffers, light, overlay)
        for (i in 0..3) {
            val stack = rack[i]
            if (stack.isEmpty) continue
            pose.pushPose()
            pose.translate(0.125 + i * 0.25, 0.763, 0.553)
            val time = (now % 120 + partial) * PI / 60
            val age = rack.hangingAge(i, now) + partial.toDouble()
            val approach = 1 - StationMotion.ease(age / 14)
            val lift = sin(PI * (age / 17).coerceIn(0.0, 1.0))
            val released = (age - 10).coerceAtLeast(0.0)
            val swing = (1 - StationMotion.ease(released / 41)) * sin(released * 0.34)
            pose.translate(-0.09 * approach, 0.13 * lift * lift - 0.27 * approach, 0.42 * approach)
            val arrival = StationMotion.ease(age / 7).toFloat()
            pose.scale(arrival, arrival, arrival)
            val sway = (sin(time + i * 0.9) * 2.5 + swing * 15 + approach * 32).toFloat()
            pose.mulPose(Axis.ZP.rotationDegrees(sway))
            pose.mulPose(Axis.XP.rotationDegrees((swing * 9).toFloat()))
            pose.pushPose()
            pose.scale(0.0625f, 0.0625f, 0.0625f)
            ties.box(-0.57f, -0.08f, -0.12f, 1.14f, 0.23f, 0.24f, 0xe1c595)
            for (strand in 0..1) ties.box(-0.57f + 0.91f * strand, -1.25f, -0.12f, 0.23f, 1.17f, 0.24f, 0xcca573)
            ties.box(-0.62f, -1.58f, -0.29f, 1.24f, 0.4f, 0.58f, 0x99623b)
            pose.popPose()
            pose.translate(0.0, -0.202, 0.0)
            pose.mulPose(Axis.ZP.rotationDegrees(180f))
            pose.mulPose(Axis.YP.rotationDegrees(if (i % 2 == 0) 25f else -25f))
            val drying = if (rack.ready(i)) StationMotion.ease((rack.dryAge(i, now) + partial.toDouble()) / 16) else 0.0
            val scale = (0.34 - drying * 0.07).toFloat()
            pose.scale(scale, scale, scale)
            Minecraft.getInstance().itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay,
                pose, buffers, rack.level, i)
            pose.popPose()
        }
    }
}

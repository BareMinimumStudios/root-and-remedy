package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.StationInputs
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.properties.BlockStateProperties

class CauldronRenderer(private val model: (ResourceLocation) -> BakedModel) : BlockEntityRenderer<BrewingCauldron> {
    private var tool = ItemStack.EMPTY

    override fun render(
        pot: BrewingCauldron, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        (Minecraft.getInstance().screen as? StationFocus)?.renderFolio(pot, pose, buffers, light)
        val level = pot.level ?: return
        val game = Minecraft.getInstance()
        pose.pushPose()
        pose.translate(0.5f, 0f, 0.5f)
        pose.mulPose(Axis.YP.rotationDegrees(-pot.facing.toYRot()))
        pose.translate(-0.5f, 0f, -0.5f)
        val age = level.gameTime - pot.lastStir + partial.toDouble()
        val hand = HandMotion.of(pot)
        val turn = if (hand != null) -hand.turn else StationMotion.turn(age) +
            StationMotion.turn(level.gameTime - pot.previousStir + partial.toDouble()) +
            StationMotion.turn(level.gameTime - pot.earlierStir + partial.toDouble())
        val response = when (pot.stirStyle) {
            "fold" -> 0.55
            "pulse" -> 1.25
            else -> 1.0
        }
        val force = (hand?.speed ?: sin(PI * (age / 12).coerceIn(0.0, 1.0))) * response
        val pour = level.gameTime - pot.pourAt + partial
        val drain = StationMotion.ease((pour - 5) / 16.0).toFloat()
        if (pot.filled || pour in 0f..21f) {
            val height = if (pot.filled) 0.835f + 0.025f * pot.fill else 0.86f - drain * 0.38f
            val color = if (pot.filled) pot.color else pot.pourColor
            val time = (level.gameTime - pot.addedAt + partial.toDouble()).coerceAtLeast(0.0)
            val splash = sin(PI * ((time - 7) / 7).coerceIn(0.0, 1.0))
            surface(pose, buffers, light, overlay, color, height, force, turn, time, splash)
            if (pot.active && (time > 25 || force > 0.0)) {
                // Foam travels with the paddle, then drifts as its wake settles.
                val foam = Vessel.tone(pot.color, 221)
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
            val liquid = pot.active && !pot.ingredient.isEmpty && StationInputs.container(pot.ingredient)
            val ageIn = if (liquid) time else level.gameTime - pot.waterAt + partial.toDouble()
            val source = if (liquid) pot.ingredient else pot.waterContainer
            if (RootAndRemedy.config.showFillingContainers.get() && pot.filled && !source.isEmpty && ageIn in 0.0..17.0) {
                val move = (StationMotion.ease(ageIn / 5) * (1 - StationMotion.ease((ageIn - 12) / 5))).toFloat()
                val tint = when {
                    !liquid -> 0x69b4dc
                    StationInputs.milkReturn(source) != null -> 0xfff3d9
                    else -> 0xeba72e
                }
                pose.pushPose()
                pose.scale(0.0625f, 0.0625f, 0.0625f)
                TeaRendering(pose, buffers, light, overlay).stream(7.65f, 19f, 8f, height * 16, ageIn.toFloat() - 2, 9f, tint, 0.5f)
                pose.translate(5.9f, 21.5f - 2.25f * move, 8f)
                pose.mulPose(Axis.ZP.rotationDegrees(-104f * move))
                pose.scale(5f * move, 5f * move, 5f * move)
                game.itemRenderer.renderStatic(source, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0)
                pose.popPose()
            }
            if (pot.active && !liquid && !pot.ingredient.isEmpty && time < 72) {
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
        if (tool.isEmpty) tool = ItemStack(pot.blockState.block)
        hearth(pot, partial, pose, buffers, light, overlay)
        pose.translate(4f, 0f, 19.5f)
        if (pour in 0f..28f) tap.bottle(pour, pot.pourColor, pot.pourKind)
        pose.translate(0f, 1.5f, 0f)
        tap.lever(StationMotion.ease(pour / 5.0) - StationMotion.ease((pour - 19) / 5.0))
        pose.popPose()
        pose.pushPose()
        // Anchor the kit's angled blade at its submerged tip, in model space.
        val x = hand?.x ?: (0.19 * cos(turn))
        val z = hand?.z ?: (-0.19 * sin(turn))
        pose.translate(0.5 + x, 0.64 + force * 0.025 * sin(turn * 2), 0.5 + z)
        // A steady grip above the pot lets the blade sweep without spinning the handle.
        pose.mulPose(Axis.XP.rotationDegrees((-z * 46 + force * sin(turn) * 3).toFloat()))
        pose.mulPose(Axis.ZP.rotationDegrees((12 + x * 54).toFloat()))
        pose.translate(-0.102, 0.183, 0.3125)
        game.itemRenderer.render(tool, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model(PreparationRendering.stirrer))
        pose.popPose()
        pose.popPose()
    }

    // Reuse one grid per renderer. All cells share their corner heights and UVs.
    private val ripples = FloatArray(81)
    private val water = ResourceLocation("block/water_still")

    private fun surface(
        pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int, color: Int,
        height: Float, force: Double, turn: Double, time: Double, splash: Double
    ) {
        val sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(water)
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        val phase = -turn - 0.64
        val dx = cos(phase)
        val dz = sin(phase)
        val lean = force * 0.023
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
            val edge = minOf(i, j, 8 - i, 8 - j)
            val shade = 199 + ((y - height) * 165).toInt() - (2 - edge).coerceAtLeast(0) * 8
            vertices.addVertex(pose.last(), 0.125f + i * 0.09375f, y, 0.125f + j * 0.09375f)
                .setColor(Vessel.tone(color, shade) or -0x1000000)
                .setUv(sprite.getU(0.13f + i * 0.09f), sprite.getV(0.13f + j * 0.09f))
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

    private val flame = ResourceLocation("block/campfire_fire")
    private val hide = remedyId("block/blacksmith_bellows")

    private fun hearth(pot: BrewingCauldron, partial: Float, pose: PoseStack, buffers: MultiBufferSource,
        light: Int, overlay: Int
    ) {
        val game = Minecraft.getInstance()
        val focus = (game.screen as? StationFocus)?.takeIf { it.station === pot }
        val age = (pot.level?.gameTime ?: return) - pot.lastFireChange + partial
        val pulse = if (age in 0f..8f) sin(PI * age / 8).toFloat() else 0f
        val lit = pot.burning
        val campfire = Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, lit)
        pose.pushPose()
        // The logs sit between the feet. Their front ends project beyond the iron belly.
        pose.translate(8f, 0f, 12.35f)
        pose.scale(9.1f, 8.8f, 10.4f)
        pose.translate(-0.5f, 0f, -0.5f)
        game.blockRenderer.renderSingleBlock(campfire, pose, buffers, if (lit) LightTexture.FULL_BRIGHT else light, overlay)
        pose.popPose()

        if (lit) {
            // The bowl hides the back of the vanilla flame from above. Let the draught reach the front log.
            val fire = game.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(flame)
            val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
            val tip = 4.9f + pot.fire * 0.55f + if (pot.pumped) pulse else 0f
            fun corner(x: Float, y: Float, z: Float, u: Float, v: Float) {
                vertices.addVertex(pose.last(), x, y, z).setColor(-1).setUv(u, v)
                    .setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0f, 0f, 1f)
            }
            corner(5.25f, 2.35f, 16.8f, fire.u0, fire.v1)
            corner(10.75f, 2.35f, 16.8f, fire.u1, fire.v1)
            corner(10.75f, tip, 15.8f, fire.u1, fire.v0)
            corner(5.25f, tip, 15.8f, fire.u0, fire.v0)
        }
        // The front mount only exists during an active session.
        val travel = focus?.compression ?: HandMotion.bellows(pot) ?: return
        pose.pushPose()
        pose.translate(BellowsMount.X, BellowsMount.Y, BellowsMount.Z)
        pose.mulPose(Axis.YP.rotationDegrees(BellowsMount.YAW))
        pose.scale(BellowsMount.SCALE, BellowsMount.SCALE, BellowsMount.SCALE)
        fun board(id: ResourceLocation) {
            pose.pushPose()
            pose.scale(16f, 16f, 16f)
            pose.translate(0.5f, 0.5f, 0.5f)
            game.itemRenderer.render(tool, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model(id))
            pose.popPose()
        }
        board(PreparationRendering.bellowsBase)
        // Rotate the split Workshop Six lid around the nozzle-side hinge, keeping the bag attached at both ends.
        val angle = BellowsMount.angle(travel)
        pose.pushPose()
        pose.mulPose(Axis.ZP.rotationDegrees(angle))
        board(PreparationRendering.bellowsTop)
        pose.popPose()
        val vertices = buffers.getBuffer(Sheets.cutoutBlockSheet())
        val sprite = game.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(hide)
        val slope = tan(angle * PI / 180).toFloat()
        val back = 9.89f
        fun point(x: Float, z: Float, top: Boolean, u: Float, v: Float, nx: Float, nz: Float) {
            val y = if (top) x * slope - 0.15f else -1.99f
            vertices.addVertex(pose.last(), x, y, z).setColor(-1)
                .setUv(sprite.getU(u / 128f), sprite.getV(v / 128f))
                .setOverlay(overlay).setLight(light).setNormal(pose.last(), nx, 0f, nz)
        }
        fun panel(x: Float, z: Float, x2: Float, z2: Float, u: Float, v: Float, width: Float, nx: Float, nz: Float) {
            point(x, z, true, u, v, nx, nz)
            point(x, z, false, u, v + 9, nx, nz)
            point(x2, z2, false, u + width, v + 9, nx, nz)
            point(x2, z2, true, u + width, v, nx, nz)
        }
        panel(-3.60f, 4.4f, back, 4.4f, 51f, 26f, -17f, 0f, 1f)
        panel(back, -4.4f, -3.60f, -4.4f, 34f, 26f, 17f, 0f, -1f)
        panel(back, 4.4f, back, -4.4f, 0f, 37f, 11f, 1f, 0f)
        panel(-3.60f, -4.4f, -3.60f, 4.4f, 11f, 37f, 11f, -1f, 0f)
        pose.popPose()
    }
}

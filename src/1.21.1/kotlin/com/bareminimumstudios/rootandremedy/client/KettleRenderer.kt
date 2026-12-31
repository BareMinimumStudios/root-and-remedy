package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Batch
import com.bareminimumstudios.rootandremedy.apothecary.KettleIngredients
import com.bareminimumstudios.rootandremedy.apothecary.KettlePour
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.TablePour
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.Serving
import com.bareminimumstudios.rootandremedy.station.StationInputs
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.bareminimumstudios.rootandremedy.station.TeaKettle
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tan
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING

class KettleRenderer(private val model: (ResourceLocation) -> BakedModel) : BlockEntityRenderer<TeaKettle> {
    companion object {
        val tray = remedyId("block/roasting_tray")
        val lid = remedyId("block/stoneware_lid")
        val servicePot = remedyId("block/service_pot")
        val serviceJug = remedyId("block/service_jug")
        val parts = TeaBlend.kettles.flatMap { listOf(remedyId("block/${it}_body"), remedyId("block/${it}_lid"), remedyId("block/${it}_handle")) } + listOf(servicePot, serviceJug, lid, tray)
        fun registerCups() {
            for (cup in TeaBlend.drinkware) {
                ItemProperties.register(PreparationStations.block(cup).asItem(), remedyId("filled")) { stack, _, _, _ ->
                    stack.get(RemedyComponents.batch)?.recipe?.let { Garnish.of(it).predicate } ?: 0f
                }
            }
        }

        fun tint(stack: ItemStack, layer: Int): Int {
            if (layer != 1) return -1
            return (stack.get(RemedyComponents.batch)?.color ?: 0xffffff) or -0x1000000
        }
    }

    private val bucket = ItemStack(Items.WATER_BUCKET)
    private val bottle = ItemStack(Items.POTION)

    override fun render(
        kettle: TeaKettle, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        (Minecraft.getInstance().screen as? StationFocus)?.renderFolio(kettle, pose, buffers, light)
        val level = kettle.level ?: return
        val game = Minecraft.getInstance()
        val shape = if (kettle.blockState.`is`(PreparationStations.block("iron_kettle"))) 3 else 0
        fun part(index: Int) {
            pose.pushPose()
            pose.scale(16f, 16f, 16f)
            game.blockRenderer.modelRenderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, model(parts[shape + index]), 1f, 1f, 1f, light, overlay)
            pose.popPose()
        }
        fun item(stack: ItemStack, size: Float) {
            pose.scale(size, size, size)
            game.itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0)
        }
        fun since(start: Long) = (level.gameTime - start) + partial.toDouble()
        fun ease(value: Double) = StationMotion.ease(value).toFloat()
        val brush = PourRendering(pose, buffers, light, overlay)
        val fluid = TeaRendering(pose, buffers, light, overlay)
        val pour = since(kettle.pourAt)
        val focus = (game.screen as? StationFocus)?.takeIf { it.station === kettle }
        val remote = if (focus == null) HandMotion.remote(kettle) else null
        val hand = focus?.kettleLift ?: remote?.lift ?: 0f
        val held = if (focus != null) game.player?.mainHandItem else null
        val kind = when {
            pour <= 32 -> kettle.pourKind
            kettle.pitcher -> "jug"
            remote != null -> remote.vessel
            held != null && TeaBlend.teapot(held) -> "teapot"
            held?.`is`(PreparationStations.block("mug").asItem()) == true -> "mug"
            else -> "teacup"
        }
        val jug = kind == "jug"
        val pot = kind == "teapot"
        val motion = KettlePour(pour, hand, jug || pot, focus?.pitcherPreview ?: remote?.preview ?: 0.0)
        val lift = motion.lift
        val flow = pour.toFloat() - 10f
        val fill = ease((flow - TeaRendering.FLIGHT) / 10.0)
        val opening = (since(kettle.lidAt) / 10).coerceIn(0.0, 1.0).let { if (kettle.open) it else 1 - it }
        val off = ease((opening - 0.23) / 0.6)
        val water = since(kettle.waterAt)
        val falling = since(kettle.addedAt)
        pose.pushPose()
        pose.translate(0.5, 0.0, 0.5)
        pose.mulPose(Axis.YP.rotationDegrees(-kettle.facing.toYRot()))
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        pose.translate(-8f, 0f, -8f)

        pose.pushPose()
        val angle = motion.angle
        val lipX = motion.lipX
        val lipY = motion.lipY
        fun tip() {
            pose.translate(lipX, lipY, 8f)
            pose.mulPose(Axis.ZP.rotation(angle))
            pose.translate(-KettlePour.SPOUT_X, -KettlePour.SPOUT_Y, -8f)
        }
        tip()
        part(0)
        // Swing the bail behind the opening for the lid and the water, then lift it for service.
        val upright = if (kettle.finished) 1f else 1f - ease((pour - 27) / 9)
        val fold = ease(opening / 0.27) * (1f - upright * ease((opening - 0.73) / 0.27))
        pose.pushPose()
        pose.translate(8f, 8.75f, 8f)
        pose.mulPose(Axis.XP.rotationDegrees(-66f * fold))
        pose.translate(-8f, -8.75f, -8f)
        part(2)
        pose.popPose()
        if (off == 0f) part(1)
        val stream = ease((pour - 9) / 1.5) * (1 - ease((pour - 20) / 1.5))
        if (stream > 0) {
            // Wet the inside of the spout and carry the stream over its low edge.
            pose.pushPose()
            pose.translate(KettlePour.SPOUT_BASE_X, 4f, 8f)
            pose.mulPose(Axis.ZP.rotationDegrees(22.5f))
            brush.box(-1.53f, 4.49f, -0.32f, 1.08f, 0.14f * stream, 0.64f, kettle.pourColor)
            brush.box(-0.86f, 3.3f, -0.735f, 1.47f, 1.22f * stream, 1.47f, kettle.pourColor)
            pose.popPose()
        }
        val liquid = kettle.servings + kettle.poured * (1f - fill)
        val waterFill = ease((water - 7 - TeaRendering.FLIGHT) / 9)
        val height = 2.03f + (2.72f + 0.65f * liquid) * waterFill * liquid.coerceAtMost(1f)
        if (liquid > 0f && waterFill > 0f) {
            val progress = if (kettle.finished || pour < 32) 1f else ease(kettle.elapsed / 80.0)
            val tea = if (pour < 32) kettle.pourColor else kettle.color
            fun mix(shift: Int): Int {
                val blue = (0x5a96bc shr shift) and 255
                val target = (tea shr shift) and 255
                return (blue + (target - blue) * progress).toInt() shl shift
            }
            val color = mix(16) or mix(8) or mix(0)
            // Compensate for the pot's tilt to keep the tea horizontal.
            val slope = tan(angle)
            val left = minOf(7.76f, height + 4 * slope)
            val time = level.gameTime % 3600 + partial
            fluid.surface(left, 4f, color, slope, 1f, when {
                lift > 0f -> 0f
                water in 9.5..24.5 -> (water.toFloat() - 9.5f) / 15f
                falling in 7.0..18.0 -> (falling.toFloat() - 7f) / 11f
                kettle.running -> time % 19 / 19
                else -> 0f
            })
            if (!kettle.finished && !kettle.running && pour >= 32) for (i in 0..2) {
                if (kettle[i].isEmpty || StationInputs.container(kettle[i])) continue
                val drop = if (i == kettle.addedSlot % KettleIngredients.COLUMNS) 1 - ease(falling / 9) else 0f
                pose.pushPose()
                pose.translate(8f + (i - 1) * 1.7f, height + 0.14f + 7 * drop, 8f + (i % 2) * 1.15f)
                pose.mulPose(Axis.YP.rotationDegrees(i * 105f + time * 0.34f))
                pose.mulPose(Axis.XP.rotationDegrees(85f - 56f * drop))
                item(kettle[i], 2.65f)
                pose.popPose()
            }
        }
        if (kettle.roastTicks >= 0) {
            pose.pushPose()
            pose.translate(0f, -3.25f * (1 - ease(falling / 7)), 0f)
            pose.scale(16f, 16f, 16f)
            game.blockRenderer.modelRenderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, model(tray), 1f, 1f, 1f, light, overlay)
            pose.popPose()
            // Opening a closed kettle and adding the beans can share one server tick.
            // Keep the beans clear until the lid is beside the tray.
            val arrival = falling - if (kettle.addedAt == kettle.lidAt) 7.0 else 0.0
            val count = if (arrival >= 0) kettle[0].count else 0
            val drop = 1f - ease(arrival / 8)
            val time = if (kettle.heated && kettle.roast?.next != null) level.gameTime % 3600 + partial else 0f
            for (i in 0 until count.coerceAtMost(3)) {
                val phase = time * 0.32f + i * 2.1f
                val bounce = if (time == 0f) 0f else sin(phase).coerceAtLeast(0f)
                pose.pushPose()
                val x = if (count == 1) 8f else if (count == 2) 6.3f + i * 3.4f else 5.97f + i * 2.03f
                val z = if (count < 3) 8f else if (i == 1) 9.55f else 6.65f
                pose.translate(x, 5.55f + 6f * drop + bounce * bounce * 0.32f, z + sin(phase * 0.5f) * 0.14f)
                pose.mulPose(Axis.YP.rotationDegrees(100f * i + 12f * sin(phase)))
                pose.mulPose(Axis.XP.rotationDegrees(88f - 47f * drop + 23f * bounce))
                item(kettle[0], ease(arrival / 2) * if (count == 1) 5.25f else 3.95f)
                pose.popPose()
            }
        }
        pose.popPose()
        if (off > 0) {
            pose.pushPose()
            val side = kettle.blockPos.relative(kettle.facing.counterClockWise)
            val counter = side.below()
            val rest = level.getBlockState(counter).isFaceSturdy(level, counter, Direction.UP) &&
                level.getBlockState(side).getCollisionShape(level, side).isEmpty
            val arc = sin(PI.toFloat() * off)
            if (rest) {
                pose.translate(8f + 9.4f * off, 9.1f - 8.5f * off + 6.8f * arc, 8f + 3.75f * off)
                pose.mulPose(Axis.YP.rotationDegrees(12f * off))
                pose.mulPose(Axis.XP.rotationDegrees(-16f * arc))
            } else {
                tip()
                pose.translate(8f + 5.85f * off, 9.1f - 5f * off + 6.4f * arc, 8f)
                pose.mulPose(Axis.ZP.rotationDegrees(-88f * off))
            }
            pose.translate(-8f, -9.1f, -8f)
            part(1)
            pose.popPose()
        }
        val extra = kettle[kettle.addedSlot]
        if (falling in 0.0..17.0 && !extra.isEmpty && StationInputs.container(extra) &&
            RootAndRemedy.config.showFillingContainers.get()) {
            val move = ease(falling / 5) * (1 - ease((falling - 12) / 5))
            val tint = if (StationInputs.milkReturn(extra) != null) 0xfff3d9 else 0xeba72e
            fluid.stream(7.65f, 13.24f, 8f, height, falling.toFloat() - 2, 9f, tint, 0.4f)
            pose.pushPose()
            pose.translate(5.9f, 15.8f - 2.25f * move, 8f)
            pose.mulPose(Axis.ZP.rotationDegrees(-104f * move))
            item(extra, 5f * move)
            pose.popPose()
        }
        if (water in 5.0..22.0 && kettle.servings > 0 && (extra.isEmpty || !StationInputs.container(extra))) {
            val move = ease((water - 5) / 5) * (1 - ease((water - 17) / 5))
            fluid.stream(7.65f, 13.24f, 8f, height, water.toFloat() - 7, 9f, 0x69b4dc, 0.46f)
            pose.pushPose()
            pose.translate(5.9f, 15.8f - 2.25f * move, 8f)
            pose.mulPose(Axis.ZP.rotationDegrees(-104f * move))
            val source = if (RootAndRemedy.config.showFillingContainers.get() && !kettle.waterContainer.isEmpty)
                kettle.waterContainer else if (kettle.servings == 3) bucket else bottle
            item(source, 5f * move)
            pose.popPose()
        }
        val receiving = if (jug || pot) motion.travel > 0f else pour in 0.0..32.0 || hand > 0.01f
        if (receiving) {
            val top = if (jug) 1f + TablePour.PORTION_HEIGHT * kettle.poured else if (pot) 1f + kettle.poured * 1.1f else 2.94f
            pose.pushPose()
            pose.translate(motion.targetX, 0f, motion.targetZ)
            if (jug) pose.scale(TablePour.SCALE, TablePour.SCALE, TablePour.SCALE)
            pose.mulPose(Axis.YP.rotationDegrees(if (pot) 0f else if (jug) 180f else 175f))
            pose.translate(-8f, 0f, -8f)
            val floor = if (jug) 1f else 0.81f
            val surface = floor + (top - floor) * fill
            val amount = if (pour <= 32) fill else 0f
            if (pot) {
                if (amount > 0) fluid.surface(surface, 3f, kettle.pourColor, corner = 1.5f)
            } else fluid.serving(if (amount > 0) surface else 0f, jug, kettle.pourColor, kettle.pourRecipe, amount, pouring = true, tall = jug)
            tableModel(PreparationStations.block(kind).defaultBlockState(), pose, buffers, light, overlay)
            pose.popPose()
            fluid.stream(lipX, lipY + 0.03f, motion.targetX, if (jug) surface * TablePour.SCALE else surface, flow, 10f, kettle.pourColor, 0.32f, motion.targetZ)
        }
        pose.popPose()
    }
}

private fun tableModel(state: BlockState, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
    val renderer = Minecraft.getInstance().blockRenderer
    pose.scale(16f, 16f, 16f)
    renderer.modelRenderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
        renderer.getBlockModel(state.block.defaultBlockState()), 1f, 1f, 1f, light, overlay)
}

class ServingRenderer(private val model: (ResourceLocation) -> BakedModel) : BlockEntityRenderer<Serving> {
    override fun render(
        pot: Serving, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val now = pot.level?.gameTime ?: return
        val drink = pot.drink
        val state = pot.blockState
        val jug = state.`is`(PreparationStations.block("jug"))
        val fluid = TeaRendering(pose, buffers, light, overlay)
        val entry = StationMotion.ease(((now - pot.placedAt) + partial.toDouble()) / 9).toFloat()
        val age = (now - pot.pourAt) + partial
        pose.pushPose()
        pose.scale(0.0625f, 0.0625f, 0.0625f)
        pose.translate(8f, 0f, 8f)
        pose.mulPose(Axis.YP.rotationDegrees(-state.getValue(HORIZONTAL_FACING).toYRot()))
        pose.translate(-8f, 0f, -8f)
        if (pot.single) arrangement(pose, buffers, light, overlay, fluid, state, drink, pot.servings, entry)
        else serve(pot, fluid, pose, buffers, light, overlay, age, entry, jug)
        pose.popPose()
    }

    private fun serve(
        pot: Serving, fluid: TeaRendering, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int,
        age: Float, entry: Float, jug: Boolean
    ) {
        val motion = if (age >= 0 && age < TablePour.TICKS && pot.servedRecipe != null)
            TablePour(age, pot.servings) else null
        val portions = motion?.portions ?: pot.servings.toFloat()
        val color = if (motion != null) pot.pourColor else pot.drink?.color ?: 0
        val recipe = if (motion != null) pot.servedRecipe else pot.drink?.recipe
        pose.pushPose()
        val size = if (jug) TablePour.SCALE else 1f
        val tipX = if (jug) TablePour.SPOUT else 3f
        val tipY = if (jug) TablePour.HEIGHT else 5f
        val lipX = if (motion == null) 8f + (tipX - 8f) * size else if (jug) motion.lipX else motion.potX
        val lipY = if (motion == null) tipY * size else if (jug) motion.lipY else motion.potY
        if (motion == null) settle(pose, entry)
        pose.translate(lipX, lipY, 8f)
        if (motion != null) pose.mulPose(Axis.ZP.rotationDegrees(if (jug) motion.angle else 39f * motion.tilt))
        pose.scale(size, size, size)
        pose.translate(-tipX, -tipY, -8f)
        if (jug) {
            fluid.serving(1f + TablePour.PORTION_HEIGHT * portions, true, color, recipe, portions.coerceAtMost(1f),
                tilt = motion?.tilt ?: 0f, tall = true)
        } else {
            pose.pushPose()
            pose.scale(16f, 16f, 16f)
            Minecraft.getInstance().blockRenderer.modelRenderer.renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model(KettleRenderer.lid), 1f, 1f, 1f, light, overlay)
            pose.popPose()
        }
        tableModel(pot.blockState, pose, buffers, light, overlay)
        pose.popPose()
        if (motion == null) return
        val glass = pot.pourKind == "tea_glass"
        val surface = if (glass) 0.48f + 4.12f * motion.fill else 0.81f + 2.13f * motion.fill
        pose.pushPose()
        pose.translate(TablePour.CUP_X, motion.cupY, motion.cupZ)
        pose.mulPose(Axis.YP.rotationDegrees(180f))
        pose.translate(-8f, 0f, -8f)
        if (glass) fluid.tumbler(color, recipe, motion.fill)
        else fluid.serving(surface, false, color, recipe, motion.fill)
        tableModel(PreparationStations.block(pot.pourKind).defaultBlockState(), pose, buffers, light, overlay)
        pose.popPose()
        fluid.stream(lipX, lipY, TablePour.CUP_X, surface, motion.flow, TablePour.DURATION,
            color, 0.25f, motion.cupZ)
    }

    private fun settle(pose: PoseStack, progress: Float) {
        pose.translate(0f, 3.2f * (1 - progress), 1.6f * (1 - progress))
    }

    private fun arrangement(
        pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int, fluid: TeaRendering,
        state: BlockState, drink: Batch?, count: Int, entry: Float
    ) {
        fun cup() {
            if (state.`is`(PreparationStations.block("tea_glass"))) fluid.tumbler(drink?.color ?: 0, drink?.recipe)
            else if (drink != null) fluid.serving(2.94f, false, drink.color, drink.recipe)
            tableModel(state, pose, buffers, light, overlay)
        }
        if (count <= 1 || drink == null) {
            settle(pose, entry)
            cup()
            return
        }
        for (side in -1..1 step 2) {
            pose.pushPose()
            val spread = if (count == 2 && side > 0) entry else 1f
            val forward = if (count == 3) TablePour.SET_FORWARD * entry else 0f
            pose.translate(8f + side * TablePour.PAIR_OFFSET * spread, 0f, 8f + forward)
            if (count == 2 && side < 0) settle(pose, entry)
            pose.mulPose(Axis.YP.rotationDegrees(if (side < 0) 192f else -12f * spread))
            pose.translate(-8f, 0f, -8f)
            cup()
            pose.popPose()
        }
        if (count != 3) return
        pose.pushPose()
        pose.translate(8f, 4f * (1 - entry), 4.5f - 1.5f * (1 - entry))
        pose.mulPose(Axis.YP.rotationDegrees(-6f))
        pose.translate(-8f, 0f, -8f)
        if (state.`is`(PreparationStations.block("tea_glass"))) {
            fluid.serving(2.48f, true, drink.color, drink.recipe)
            pose.scale(16f, 16f, 16f)
            Minecraft.getInstance().blockRenderer.modelRenderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, model(KettleRenderer.serviceJug), 1f, 1f, 1f, light, overlay)
        } else {
            fun glaze(shift: Int) = 0.28f + ((drink.color shr shift) and 255) * (0.72f / 255f)
            pose.scale(16f, 16f, 16f)
            Minecraft.getInstance().blockRenderer.modelRenderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()),
                null, model(KettleRenderer.servicePot), glaze(16), glaze(8), glaze(0), light, overlay)
        }
        pose.popPose()
    }
}

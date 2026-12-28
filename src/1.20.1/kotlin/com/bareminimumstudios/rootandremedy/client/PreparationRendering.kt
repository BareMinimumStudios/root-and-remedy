package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Caffeinated
import com.bareminimumstudios.rootandremedy.apothecary.OilRules
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.apothecary.WeaponOils
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.compat.TeaLeaf
import com.bareminimumstudios.rootandremedy.herb.HerbBlock
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.KettleInfusions
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.PairedStation
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.Sheets
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.item.ItemProperties
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.util.RandomSource
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

object PreparationRendering {
    val bellowsBase = remedyId("block/bellows_base")
    val bellowsTop = remedyId("block/bellows_top")
    val pestle = remedyId("block/pestle")
    val stirrer = remedyId("block/stirrer")

    fun registerHerbModels() {
        val dried = remedyId("dried")
        val ground = remedyId("ground")
        for (name in Herbs.species) {
            val item = Herbs.ingredient(name)
            ItemProperties.register(item, ground) { stack, _, _, _ ->
                val grade = stack.get(RemedyComponents.ground)?.consistency
                if (grade == null) 0f else (grade.ordinal + 1) * 0.25f
            }
            ItemProperties.register(item, dried) { stack, _, _, _ ->
                if (stack.get(RemedyComponents.dried) == true) 1f else 0f
            }
        }
    }

    fun tooltip(stack: ItemStack, lines: MutableList<Component>) {
        if (RootAndRemedy.config.layeredTooltips.get()) ApothecaryTips.append(stack, lines)
        else basicHints(stack, lines)
    }

    fun basicHints(stack: ItemStack, lines: MutableList<Component>) {
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        if (id.namespace != MOD_ID && RootAndRemedy.config.ingredientHints.get() && IngredientBridge.accepts(stack)) {
            stack.tags.map { it.location() }
                .filter { it.namespace == "c" && it.path.startsWith("herbs/") }
                .map { it.path.removePrefix("herbs/") }.filter { it in Herbs.species }
                .sorted().findFirst().ifPresent { herb ->
                    lines.add(Component.translatable("tooltip.rootandremedy.substitute",
                        Component.translatable("tag.item.c.herbs.$herb")).withStyle(ChatFormatting.GRAY))
                }
        }
        if (id.namespace == MOD_ID && !stack.has(RemedyComponents.ground) && !stack.has(RemedyComponents.dried)) {
            val hint = when (id.path) {
                "tea_cutting" -> "cutting"
                "tea_leaf" -> "leaf"
                "coffee_cherry" -> "cherry"
                "coffee_beans" -> "beans"
                "golden_coffee_beans" -> "golden"
                "light_roast", "roasted_coffee", "dark_roast" -> "roast"
                "ginseng", "ginger" -> "roots"
                in Herbs.species -> "sprig"
                else -> null
            }
            if (hint != null) lines.add(Component.translatable("tooltip.rootandremedy.$hint").withStyle(ChatFormatting.GRAY))
        }
        val batch = stack.get(RemedyComponents.batch)
        if (id.namespace == MOD_ID && id.path in setOf("crushed_seeds", "crushed_sunflower"))
            lines.add(Component.translatable("guide.rootandremedy.${id.path}").withStyle(ChatFormatting.YELLOW))
        if (batch != null && (TeaBlend.cup(stack) || TeaBlend.jug(stack) || id.path == "teapot") &&
            (!TeaBlend.isCoffee(batch.recipe) || batch.quality < Quality.STANDARD) && !stack.has(RemedyComponents.dose))
            lines.add(KettleInfusions.effect(batch)?.let {
                Component.translatable("tea.rootandremedy.benefit", Component.translatable(it.descriptionId), it.duration / 20)
                    .withStyle(ChatFormatting.GREEN)
            } ?: Component.translatable("tooltip.rootandremedy.plain").withStyle(ChatFormatting.GRAY))
        if (batch != null && batch.quality >= Quality.STANDARD) {
            TeaBlend.coffee(batch.recipe)?.let { roast ->
                val speed = Caffeinated.speed(roast)
                val ticks = Caffeinated.durationTicks(roast)
                if (speed > 0 && ticks > 0) lines.add(Component.translatable("tooltip.rootandremedy.caffeine",
                    speed, (ticks + 19) / 20).withStyle(ChatFormatting.GOLD))
            }
        }
        stack.get(RemedyComponents.coating)?.let { oil ->
            val effect = Component.translatable(oil.effect.toLanguageKey("effect"))
            if (oil.effect.path in OilRules.strengths) {
                effect.append(Component.translatable("tooltip.rootandremedy.oil_level", WeaponOils.strength(oil)))
            }
            lines.add(Component.translatable("tooltip.rootandremedy.coating", effect, oil.charges)
                .withStyle(ChatFormatting.GOLD))
        }
        if (stack.get(RemedyComponents.dried) == true) {
            val key = if (IngredientBridge.teaLeaf(stack) == TeaLeaf.GREEN) "tag.item.rootandremedy.green_leaves"
                else "tooltip.rootandremedy.dried"
            lines.add(Component.translatable(key).withStyle(ChatFormatting.GOLD))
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
        (Minecraft.getInstance().screen as? StationFocus)?.renderFolio(mortar, pose, buffers, light)
        val game = Minecraft.getInstance()
        val level = mortar.level ?: return
        pose.pushPose()
        pose.translate(0.5, 0.0, 0.5)
        pose.mulPose(Axis.YP.rotationDegrees(-PairedStation.facing(mortar.blockState).toYRot()))
        pose.translate(-0.5, 0.0, -0.5)
        val scale = Mortar.SCALE.toFloat()
        pose.translate((1 - scale) / 2, 0f, (1 - scale) / 2)
        pose.scale(scale, scale, scale)
        val age = level.gameTime - mortar.lastStroke + partial.toDouble()
        val loaded = !mortar[0].isEmpty
        val strokes = mortar.grind.turns
        val dropping = loaded && strokes == 0
        val travel = StationMotion.ease(age / 4.0)
        val hand = HandMotion.of(mortar)
        val angle = if (strokes == 0) -0.75 else
            StationMotion.sweep(mortar.previousSector, mortar.grind.sector, age / 4.0)
        val pressureAge = level.gameTime - mortar.judgmentAt + partial.toDouble()
        val press = if (mortar.hitCue) sin(PI * (pressureAge / 5.0).coerceIn(0.0, 1.0)) else 0.0
        val drop = if (dropping) 1 - StationMotion.ease(age / 11.0) else 0.0
        val contact = strokes > 0 && age >= 1.0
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
                val atlas = sprite.atlasLocation()
                val vertices = buffers.getBuffer(if (atlas == InventoryMenu.BLOCK_ATLAS) Sheets.cutoutBlockSheet()
                    else RenderType.entityCutout(atlas))
                val hop = if (contact) sin(PI * ((age - 1.0) / 3).coerceIn(0.0, 1.0)) else 0.0
                val rotation = hand?.turn?.times(0.24) ?: ((strokes - 1 + travel) * 0.36 * mortar.grind.direction)
                val bits = 8 + (84 * fineness).toInt()
                val radius = (0.049 - 0.033 * fineness).toFloat()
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
        // The tip stays under the cursor. Lift between strokes as the hand sweeps
        // across the bowl and seat the pestle firmly on a timed press.
        val lift = if (hand == null) 0.0 else
            grip * hand.speed * (1 - press) * (1 - cos(4 * hand.turn)) * 0.019
        pose.pushPose()
        pose.translate(0.5 + xTip, 0.291 + lift - grip * 0.017 - press * 0.021, 0.5 + zTip)
        pose.mulPose(Axis.XP.rotationDegrees((-zTip * 34 + leanZ * 155).toFloat()))
        pose.mulPose(Axis.ZP.rotationDegrees((-13 + xTip * 41 - leanX * 155 + 6 * press).toFloat()))
        pose.mulPose(Axis.YP.rotation(((hand?.turn ?: 0.0) * -0.32).toFloat()))
        pose.translate(0.0, 0.5, 0.0)
        game.itemRenderer.render(tool, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, pestle())
        pose.popPose()
        pose.popPose()
    }
}

class RackRenderer : BlockEntityRenderer<DryingRack> {
    private val driedSprigs = WeakHashMap<ItemStack, ItemStack>()
    private data class Stem(val x: Double, val y: Double) {
        val tilt = Math.toDegrees(atan2(x, y)).toFloat().coerceIn(-50f, 50f)
    }
    private val stems = WeakHashMap<TextureAtlasSprite, Stem>()

    // Find the base of each cutting, including diagonal leaves and packs with extra padding.
    private fun stem(sprite: TextureAtlasSprite) = stems.getOrPut(sprite) {
        val pixels = sprite.contents()
        val width = pixels.width()
        val height = pixels.height()
        for (y in height - 1 downTo height / 2) {
            val row = (0 until width).filterNot { pixels.isTransparent(0, it, y) }
            if (row.isNotEmpty()) {
                return@getOrPut Stem((row.average() + 0.5) / width - 0.5, (y.toDouble() / height - 0.5).coerceAtLeast(0.08))
            }
        }
        Stem(0.0, 0.35)
    }
    private val random = RandomSource.create()

    // Use the same geometry as the opaque item, including its extruded edges.
    // The actual stack stays fresh until the server finishes the countdown.
    private fun fade(
        stack: ItemStack, progress: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        val preview = driedSprigs.getOrPut(stack) { IngredientBridge.dry(stack.copy()) }
        val model = Minecraft.getInstance().itemRenderer.getModel(preview, null, null, 0)
        if (model.isCustomRenderer || model.isGui3d) return
        model.transforms.getTransform(ItemDisplayContext.FIXED).apply(false, pose)
        pose.translate(-0.5, -0.5, -0.5)
        val type = if (model is PreparedModel) RenderType.entityTranslucentCull(model.particleIcon.atlasLocation())
            else Sheets.translucentItemSheet()
        val vertices = buffers.getBuffer(type)
        random.setSeed(42L)
        for (quad in model.getQuads(null, null, random)) {
            vertices.fadingQuad(pose.last(), quad, progress, light, overlay)
        }
    }

    override fun render(
        rack: DryingRack, partial: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        (Minecraft.getInstance().screen as? StationFocus)?.renderFolio(rack, pose, buffers, light)
        val now = rack.level?.gameTime ?: return
        val ties = PourRendering(pose, buffers, light, overlay)
        for (i in 0..3) {
            val stack = rack[i]
            if (stack.isEmpty) continue
            pose.pushPose()
            pose.translate(0.5, 0.0, 0.5)
            pose.mulPose(Axis.YP.rotationDegrees(-PairedStation.facing(rack.blockState).toYRot()))
            pose.translate(-0.375 + i * 0.25, 0.763, 0.053)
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
            val leaf = IngredientBridge.teaLeaf(stack)
            val sprig = (stack.item as? BlockItem)?.block is HerbBlock ||
                leaf == TeaLeaf.OOLONG || leaf == TeaLeaf.BLACK || stack.`is`(Herbs.ingredient("tea_leaf"))
            val renderer = Minecraft.getInstance().itemRenderer
            val base = renderer.getModel(stack, rack.level, null, i)
            val anchor = if (sprig || base.isGui3d || base.isCustomRenderer) null else stem(base.particleIcon)
            pose.translate(0.0, if (sprig || anchor != null) -0.086 else -0.202, 0.0)
            pose.mulPose(Axis.ZP.rotationDegrees(180f))
            pose.mulPose(Axis.YP.rotationDegrees(if (i % 2 == 0) 25f else -25f))
            val progress = rack.drying(i, now, partial)
            val scale = if (leaf != null) {
                val passes = leaf.ordinal + if (rack.processing(i)) progress else 0f
                0.29f - passes * 0.018f
            } else if (sprig) {
                0.29f - progress * 0.05f
            } else 0.34f - progress * 0.07f
            pose.scale(scale, scale, scale)
            if (sprig) {
                // FIXED mirrors the diagonal cuttings. Keep the stem in the knot as they shrink.
                pose.mulPose(Axis.ZP.rotationDegrees(-36f))
                pose.translate(-4.0 / 16, 5.0 / 16, 0.0)
            } else if (anchor != null) {
                pose.mulPose(Axis.ZP.rotationDegrees(anchor.tilt))
                pose.translate(anchor.x, anchor.y, 0.0)
            }
            // Keep the fresh base in the same immediate draw queue as the dynamic texture.
            // The normal block sheet batches it until after the translucent pass.
            val source = if (anchor == null || !rack.processing(i)) buffers else MultiBufferSource { type ->
                if (type == Sheets.cutoutBlockSheet() || type == Sheets.translucentItemSheet() ||
                    type == Sheets.translucentCullBlockSheet() || type == Sheets.solidBlockSheet()) {
                    buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS))
                } else buffers.getBuffer(type)
            }
            renderer.render(stack, ItemDisplayContext.FIXED, false, pose, source, light, overlay, base)
            if (rack.processing(i) && progress > 0f) fade(stack, progress, pose, buffers, light, overlay)
            pose.popPose()
        }
    }
}

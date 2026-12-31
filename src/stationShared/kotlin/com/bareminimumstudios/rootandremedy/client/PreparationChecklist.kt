package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.KettleIngredients
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePage
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.bareminimumstudios.rootandremedy.station.*
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

private fun GuidePage.text(key: String) = lines.firstNotNullOfOrNull {
    (it.contents as? TranslatableContents)?.takeIf { text -> text.key == key }
}

internal fun GuidePage.collectionTool(station: StationInventory): Item? = when {
    id.path.startsWith("station/") -> null
    station is BrewingCauldron && text("work.rootandremedy.wax") != null -> Items.STICK
    station is BrewingCauldron || station is Alembic || station is WoodenHive -> Items.GLASS_BOTTLE
    station is TeaKettle -> stack.item
    else -> null
}

internal fun GuidePage.checklist(station: StationInventory, fallback: Component): Component {
    if (!RootAndRemedy.config.preparationChecklist.get()) return fallback
    val tool = collectionTool(station) ?: return fallback
    val result = Component.empty().append(stack.hoverName)
    fun line(color: ChatFormatting, key: String, vararg args: Any) {
        result.append("\n").append(Component.translatable("book.rootandremedy.$key", *args).withStyle(color))
    }
    val level = GuidePayload.mastery
    val locked = mastery > level
    if (mastery > 1) line(if (locked) ChatFormatting.RED else ChatFormatting.GREEN, "level", level, mastery)
    val batch = when (station) {
        is BrewingCauldron -> if (station.bottles == 0) station.fill else 1
        is TeaKettle -> station.servings.coerceAtLeast(1)
        else -> 1
    }
    val config = RootAndRemedy.config
    val mask = GuidePayload.available[id]
    val inventory = Minecraft.getInstance().player?.inventory
    val details = config.supplyDetails.get() && config.bookAvailability.get() && inventory != null
    fun quantity(matches: (ItemStack) -> Boolean): Int {
        if (inventory == null) return 0
        var count = 0
        for (slot in 0 until 36) {
            val held = inventory.getItem(slot)
            if (!held.isEmpty && matches(held)) count += held.count
        }
        return count
    }
    fun check(have: Boolean, key: String, vararg args: Any) =
        line(if (have) ChatFormatting.GREEN else ChatFormatting.RED, key, *args)

    if (details && !locked && station is BrewingCauldron && station.bottles == 0) {
        val water = station.filled
        val fuel = station.fuelLeft(station.level?.gameTime ?: 0L) > 0
        check(water || quantity { StationInputs.waterReturn(it) != null } > 0, if (water) "filled" else "bucket")
        check(fuel || quantity { StationInputs.fuel(it) } > 0, if (fuel) "lit" else "fuel")
    }
    if (details && !locked && station is TeaKettle && !station.finished) {
        if (station.servings == 0) check(quantity { StationInputs.waterReturn(it) != null || it.isWaterBottle() } > 0, "water_choice")
        if (!station.hasHeatSource) line(ChatFormatting.RED, "heater")
    }
    when {
        locked -> Unit
        station is Alembic && id.path.startsWith("brew/") -> line(ChatFormatting.GRAY, "needs_infusion")
        mask == -1 -> line(ChatFormatting.RED, "reduce")
        mask != null && inputs.isNotEmpty() -> {
            val missing = inputs.indices.filter { mask and (1 shl it) == 0 }
            if (missing.isEmpty()) line(ChatFormatting.GREEN, "supplied")
            else {
                // A recipe can require a preparation or a grade that its example icon doesn't show.
                val steps = lines.mapNotNull { it.contents as? TranslatableContents }
                    .filter { it.key == "brew.rootandremedy.step" }
                for (i in missing.take(3)) {
                    val name = when {
                        station is TeaKettle && i == 0 -> text("guide.rootandremedy.tea")?.args?.getOrNull(1)
                        station is TeaKettle && i == 1 -> Component.translatable("brew.rootandremedy.dried", inputs[i].hoverName)
                        else -> steps.getOrNull(i)?.args?.firstOrNull()
                    } ?: inputs[i].hoverName
                    val loaded = if (station is TeaKettle && i < KettleIngredients.COLUMNS)
                        KettleIngredients.portions(i, station.servings) { !station[it].isEmpty } else 0
                    if (loaded >= batch) line(ChatFormatting.RED, "different", name)
                    else line(ChatFormatting.RED, "missing_step", name, batch - loaded)
                }
                if (missing.size > 3) line(ChatFormatting.RED, "more", missing.size - 3)
            }
        }
    }
    when {
        station is TeaKettle && !TeaBlend.jug(stack) -> {
            if (!details) line(ChatFormatting.GOLD, "cups", batch)
            else if (quantity { TeaBlend.teapot(it) && it.emptyVessel() } > 0) line(ChatFormatting.GREEN, "pot_ready")
            else {
                val cups = quantity { TeaBlend.emptyCup(it) && !TeaBlend.glass(it) }
                check(cups >= batch, "cup_count", cups.coerceAtMost(batch), batch)
            }
        }
        station is BrewingCauldron && tool == Items.GLASS_BOTTLE -> {
            val perBatch = text("brew.rootandremedy.guide")?.args?.getOrNull(2) as? Number
            val required = if (station.bottles > 0 && station.guideRecipe?.let {
                id.path == "brew/${it.namespace}/${it.path}"
            } == true) station.bottles else batch * (perBatch?.toInt() ?: 1)
            val bottles = if (details) quantity { it.item == tool } else 0
            if (details) check(bottles >= required, "bottle_count", bottles.coerceAtMost(required), required)
            else line(ChatFormatting.GOLD, "collect", required, tool.defaultInstance.hoverName)
        }
        station is WoodenHive && !station[0].isEmpty -> line(ChatFormatting.GREEN, "mounted")
        details -> check(quantity { if (tool == Items.STICK) StationInputs.stick(it) else it.item == tool && it.emptyVessel() } > 0, "bring", tool.defaultInstance.hoverName)
        else -> line(ChatFormatting.GOLD, "bring", tool.defaultInstance.hoverName)
    }
    return result
}

internal fun preparationHint(step: TranslatableContents, original: Component): Component {
    if (!RootAndRemedy.config.supplyDetails.get()) return original
    val name = step.args.getOrNull(if (step.key == "guide.rootandremedy.tea") 1 else 0) as? Component ?: return original
    val kind = name.contents as? TranslatableContents ?: return original
    val ground = kind.key == "brew.rootandremedy.ground"
    val raw = if (ground) kind.args.getOrNull(1) as? Component ?: return original else name
    val underlying = raw.contents as? TranslatableContents
    val dried = underlying?.key == "brew.rootandremedy.dried"
    if (!ground && !dried) return original
    val route = Component.empty().append(if (dried) underlying.args.firstOrNull() as? Component ?: raw else raw)
    if (dried) route.append(StationNotes.label("dry"))
    if (ground) route.append(StationNotes.label("mill", kind.args[0]))
    return route.withStyle(ChatFormatting.AQUA).append("\n").append(original.copy().withStyle(ChatFormatting.WHITE))
}

internal fun TeaKettle.infusionResult(): Component? {
    if (!finished || !RootAndRemedy.config.infusionHints.get()) return null
    val recipe = infusion ?: return null
    val required = KettleInfusions.level(recipe)
    return when {
        brewMastery < required -> StationNotes.label("weak", brewMastery, required)
        bitter || steep.progress(elapsed) - steep.ticks > KettleInfusions.window(recipe) ->
            StationNotes.label("missed", KettleInfusions.window(recipe) / 20f)
        else -> StationNotes.label("infused", Component.translatable("tea.rootandremedy.${recipe.id}"))
    }
}

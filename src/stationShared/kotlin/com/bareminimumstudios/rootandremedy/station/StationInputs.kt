package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

/** A null result rejects the input. EMPTY means a worn pail broke on this use. */
internal object StationInputs {
    private fun tag(path: String) = TagKey.create(Registries.ITEM, remedyId(path))
    private val water = tag("water_buckets")
    private val milk = tag("milk_buckets")
    private val honey = tag("honey_bottles")
    private val excluded = tag("unsafe_buckets")
    private val fuels = tag("cauldron_fuels")
    private val sticks = tag("wooden_rods")
    private val sugar = tag("sugars")
    private val berries = tag("sweet_berries")
    private val sunflower = tag("sunflowers")
    private val pumpkin = tag("pumpkin_seeds")
    private val config get() = RootAndRemedy.config

    fun fuel(stack: ItemStack) = stack.`is`(fuels) && IngredientBridge.accepts(stack)
    fun stick(stack: ItemStack) = stack.`is`(sticks) && IngredientBridge.accepts(stack)
    fun sugar(stack: ItemStack) = stack.`is`(sugar) && !container(stack)
    fun berries(stack: ItemStack) = stack.`is`(berries)
    fun crushed(stack: ItemStack) = when {
        stack.`is`(sunflower) -> "crushed_sunflower"
        stack.`is`(pumpkin) -> "crushed_seeds"
        else -> null
    }

    fun waterReturn(stack: ItemStack): ItemStack? {
        if (stack.isEmpty || !stack.`is`(water) || stack.`is`(milk) || stack.`is`(excluded) || stack.`is`(honey)) return null
        return empty(stack, Items.WATER_BUCKET == stack.item, config.waterBuckets.get())
    }

    fun milkReturn(stack: ItemStack): ItemStack? {
        if (stack.isEmpty || !stack.`is`(milk) || stack.`is`(water) || stack.`is`(excluded) || stack.`is`(honey)) return null
        return empty(stack, Items.MILK_BUCKET == stack.item, config.milkBuckets.get())
    }

    fun honeyReturn(stack: ItemStack): ItemStack? {
        if (stack.isEmpty || !stack.`is`(honey) || stack.`is`(water) || stack.`is`(milk) ||
            stack.`is`(excluded) || !IngredientBridge.accepts(stack)) return null
        if (stack.item == Items.HONEY_BOTTLE) return ItemStack(Items.GLASS_BOTTLE)
        return if (config.honeyBottles.get()) genericReturn(stack) else null
    }

    fun container(stack: ItemStack) = stack.`is`(milk) || stack.`is`(water) || stack.`is`(honey)

    fun accepts(stack: ItemStack) = when {
        stack.`is`(milk) -> milkReturn(stack) != null
        stack.`is`(water) -> waterReturn(stack) != null
        stack.`is`(honey) -> honeyReturn(stack) != null
        else -> true
    }

    private fun empty(stack: ItemStack, vanilla: Boolean, enabled: Boolean): ItemStack? {
        if (!IngredientBridge.accepts(stack)) return null
        if (vanilla) return ItemStack(Items.BUCKET)
        if (!enabled) return null
        val id = BuiltInRegistries.ITEM.getKey(stack.item).toString()
        if (id == "temperandtang:water_pail" || id == "temperandtang:milk_pail") {
            if (!config.woodenPails.get()) return null
            val pail = containerItem("temperandtang:wooden_pail") ?: return null
            val wear = readPailWear(stack).coerceIn(0, 5) + 1
            if (wear >= 5) return ItemStack.EMPTY
            writePailWear(pail, wear)
            return pail
        }
        return genericReturn(stack)
    }

    // Never infer an empty item from a name or turn an unknown container into free iron.
    private fun genericReturn(stack: ItemStack): ItemStack? {
        val override = config.emptyContainers.get()[BuiltInRegistries.ITEM.getKey(stack.item).toString()]
        val result = if (override != null) containerItem(override) ?: return null
            else PreparationStations.remainder(stack.copyWithCount(1))
        return result.takeIf { !it.isEmpty && it.count == 1 && !container(it) && it.item != stack.item }
    }
}

// Simulate the whole set first. Three pails may have three different wear levels.
internal fun Player.canReceiveContainers(returns: List<ItemStack>): Boolean {
    if (isCreative || returns.isEmpty() || !RootAndRemedy.config.protectStationReturns.get()) return true
    val slots = MutableList(36) { inventory.getItem(it).copy() }
    for (result in returns) {
        if (result.isEmpty) continue
        val merge = slots.firstOrNull { it.isStackable && it.count < it.maxStackSize && it.matchesReturn(result) }
        if (merge != null) {
            merge.grow(1)
            continue
        }
        val empty = slots.indexOfFirst { it.isEmpty }
        if (empty < 0) {
            stationWarning(Component.translatable("station.rootandremedy.room", result.hoverName))
            return false
        }
        slots[empty] = result.copy()
    }
    return true
}

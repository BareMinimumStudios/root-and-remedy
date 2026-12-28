package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.CoffeeSource
import com.bareminimumstudios.rootandremedy.GoldenBeanSource
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

/** Keep all item IDs for old saves. Select one source for new beans of each kind. */
object CoffeeBeans {
    val raw = remedyId("coffee_beans")
    val golden = remedyId("golden_coffee_beans")
    val rustic = ResourceLocation("rusticdelight:coffee_beans")
    val herbal = ResourceLocation("herbalbrews:coffee_beans")
    val rusticGold = ResourceLocation("rusticdelight:golden_coffee_beans")
    private val rusticPatch = ResourceLocation("rusticdelight:wild_coffee")
    private val herbalPatch = ResourceLocation("herbalbrews:coffee_plant_patch")
    private val items get() = BuiltInRegistries.ITEM

    val preferredRaw: ResourceLocation? get() = when (RootAndRemedy.config.coffeeSource.get()) {
        CoffeeSource.SEPARATE -> null
        CoffeeSource.RUSTIC_DELIGHT -> if (items.containsKey(rustic)) rustic else raw
        CoffeeSource.HERBAL_BREWS -> if (items.containsKey(herbal)) herbal else raw
        CoffeeSource.ROOT_AND_REMEDY -> raw
    }

    val preferredGold: ResourceLocation? get() = when (RootAndRemedy.config.goldenBeanSource.get()) {
        GoldenBeanSource.SEPARATE -> null
        GoldenBeanSource.RUSTIC_DELIGHT -> if (items.containsKey(rusticGold)) rusticGold else golden
        GoldenBeanSource.ROOT_AND_REMEDY -> golden
    }

    fun replacesPatch(feature: ResourceLocation): Boolean = when (feature) {
        rusticPatch -> preferredRaw?.let { it != rustic } ?: false
        herbalPatch -> preferredRaw?.let { it != herbal } ?: false
        else -> false
    }

    fun acceptsPartner(id: ResourceLocation): Boolean? = when (id) {
        rustic, herbal -> preferredRaw != null
        rusticGold -> preferredGold != null
        else -> null
    }

    private fun replacement(id: ResourceLocation): ResourceLocation? = when (id) {
        raw, rustic, herbal -> preferredRaw
        golden, rusticGold -> preferredGold
        else -> null
    }?.takeUnless { it == id }

    fun hidden(stack: ItemStack) = replacement(items.getKey(stack.item)) != null

    fun output(stack: ItemStack): ItemStack {
        val id = replacement(items.getKey(stack.item)) ?: return stack
        return stack.transmuteCopy(items.get(id))
    }

    // Let Rustic Delight perform its own potion checks, including its config and disabled recipes.
    fun reagent(stack: ItemStack): ItemStack {
        if (items.getKey(stack.item) != golden || preferredGold == null || !items.containsKey(rusticGold)) return stack
        return stack.transmuteCopy(items.get(rusticGold))
    }
}

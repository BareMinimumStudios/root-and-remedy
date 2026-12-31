package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.CoffeeBeans
import com.google.gson.JsonElement
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack

/** Bind the rule to the requested ingredient, never to the tags carried by the offered stack. */
internal enum class PreparationGate(private val source: String, vararg val nativeItems: String) {
    OIL("#rootandremedy:base_oils", "rootandremedy:pressed_oil"),
    SEEDS("#rootandremedy:crushed_oilseeds", "rootandremedy:crushed_seeds", "rootandremedy:crushed_sunflower"),
    WAX("#rootandremedy:beeswax", "rootandremedy:beeswax"),
    GOLD("#rootandremedy:golden_coffee_beans", "rootandremedy:golden_coffee_beans"),
    STAR("#rootandremedy:nether_stars", "minecraft:nether_star"),
    SCRAP("#rootandremedy:netherite_scraps", "minecraft:netherite_scrap"),
    OOLONG("#rootandremedy:oolong", "rootandremedy:oolong_leaves"),
    BLACK("#rootandremedy:black_leaves", "rootandremedy:black_tea_leaves"),
    GREEN("#rootandremedy:green_leaves", "herbalbrews:dried_green_tea");

    fun accepts(stack: ItemStack): Boolean {
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        if (id.toString() in nativeItems) return true
        val config = RootAndRemedy.config
        return when (this) {
            OIL -> config.sharedBaseOils.get()
            SEEDS -> config.sharedCrushedSeeds.get()
            WAX -> config.sharedBeeswax.get()
            GOLD -> id == CoffeeBeans.preferredGold || config.sharedGoldenBeans.get()
            STAR, SCRAP -> config.sharedRareReagents.get()
            OOLONG, BLACK, GREEN -> config.sharedPreparedTea.get()
        }
    }

    companion object {
        // 1.20/1.21 encode tags as objects. Newer recipes use a "#namespace:path" string.
        fun forIngredient(input: JsonElement): PreparationGate? {
            val key = when {
                input.isJsonPrimitive -> input.asString
                input.isJsonObject -> input.asJsonObject.get("tag")?.asString?.let { "#$it" }
                else -> null
            } ?: return null
            return entries.firstOrNull { it.source == key }
        }
    }
}

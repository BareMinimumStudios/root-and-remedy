package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.BrewingMode
import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

object IngredientBridge {
    private val greenTea = ResourceLocation.parse("herbalbrews:green_tea_leaf")
    private val driedTea = ResourceLocation.parse("herbalbrews:dried_green_tea")

    fun accepts(stack: ItemStack): Boolean {
        if (RootAndRemedy.mode != BrewingMode.STANDALONE) return true
        val namespace = BuiltInRegistries.ITEM.getKey(stack.item).namespace
        return namespace == MOD_ID || namespace == "minecraft"
    }

    fun dry(stack: ItemStack): ItemStack {
        if (RootAndRemedy.mode.integrated && BuiltInRegistries.ITEM.getKey(stack.item) == greenTea) {
            val dried = BuiltInRegistries.ITEM.getOptional(driedTea).orElse(null)
            if (dried != null) return stack.transmuteCopy(dried)
        }
        stack.set(RemedyComponents.dried, true)
        return stack
    }
}

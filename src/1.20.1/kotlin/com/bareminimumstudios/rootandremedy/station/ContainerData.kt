package com.bareminimumstudios.rootandremedy.station

import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack

internal fun containerItem(id: String): ItemStack? {
    val key = ResourceLocation.tryParse(id) ?: return null
    val item = BuiltInRegistries.ITEM.getOptional(key).orElse(null) ?: return null
    return ItemStack(item)
}

internal fun readPailWear(stack: ItemStack) = stack.tag?.getCompound("temperandtang:data")?.getInt("pail_wear") ?: 0

internal fun writePailWear(stack: ItemStack, wear: Int) {
    stack.getOrCreateTagElement("temperandtang:data").putInt("pail_wear", wear)
}

package com.bareminimumstudios.rootandremedy.station

import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

internal fun containerItem(id: String): ItemStack? {
    val key = Identifier.tryParse(id) ?: return null
    val item = BuiltInRegistries.ITEM.getOptional(key).orElse(null) ?: return null
    return ItemStack(item)
}

internal fun readPailWear(stack: ItemStack) =
    stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getIntOr("pail_wear", 0) ?: 0

internal fun writePailWear(stack: ItemStack, wear: Int) {
    val data = CompoundTag()
    data.putInt("pail_wear", wear)
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data))
}

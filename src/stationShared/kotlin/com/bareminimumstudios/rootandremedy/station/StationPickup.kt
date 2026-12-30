package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

// Check the same 36 storage slots on the server before changing a station or consuming its input.
// A bottle exchanged from the last item in a stack frees its own slot.
internal fun Player.canReceive(result: ItemStack, consumeHeld: Int = 0, amount: Int = result.count): Boolean {
    if (result.isEmpty || !RootAndRemedy.config.protectStationReturns.get()) return true
    val hand = mainHandItem
    var needed = amount
    for (slot in 0 until 36) {
        val stack = inventory.getItem(slot)
        val consumed = if (stack === hand && !isCreative) consumeHeld else 0
        if (stack.isEmpty || stack.count <= consumed) needed -= result.maxStackSize
        else if (stack.isStackable && stack.matchesReturn(result)) needed -= (stack.maxStackSize - stack.count + consumed).coerceAtLeast(0)
        if (needed <= 0) return true
    }
    stationWarning(Component.translatable("station.rootandremedy.room", result.hoverName))
    return false
}

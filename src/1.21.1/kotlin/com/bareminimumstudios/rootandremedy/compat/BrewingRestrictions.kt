package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.BrewingMode
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PotionItem

object BrewingRestrictions {
    private val potions = TagKey.create(Registries.POTION, remedyId("restricted_potions"))
    private val consumables = TagKey.create(Registries.ITEM, remedyId("restricted_consumables"))

    fun restrictedPotion(stack: ItemStack): Boolean {
        if (stack.item !is PotionItem) return false
        val potion = stack.get(DataComponents.POTION_CONTENTS)?.potion()?.orElse(null) ?: return false
        return potion.`is`(potions)
    }

    fun blockUse(player: Player, stack: ItemStack): Boolean {
        if (RootAndRemedy.mode != BrewingMode.STRICT || !RootAndRemedy.config.restrictConsumption.get()) return false
        if (!stack.`is`(consumables) && !restrictedPotion(stack)) return false
        player.displayClientMessage(Component.translatable("use.rootandremedy.restricted"), true)
        return true
    }
}

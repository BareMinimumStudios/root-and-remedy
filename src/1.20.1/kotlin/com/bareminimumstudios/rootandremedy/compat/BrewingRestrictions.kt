package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.BrewingMode
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.tags.TagKey
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.PotionItem
import net.minecraft.world.item.alchemy.PotionUtils
import net.minecraft.world.item.alchemy.Potions

object BrewingRestrictions {
    private val potions = TagKey.create(Registries.POTION, remedyId("restricted_potions"))
    private val consumables = TagKey.create(Registries.ITEM, remedyId("restricted_consumables"))

    private val effects = TagKey.create(Registries.MOB_EFFECT, remedyId("restricted_effects"))

    private fun vanillaPotion(stack: ItemStack, includeWater: Boolean): Boolean {
        if (!RootAndRemedy.config.blockVanillaBrewing.get()) return false
        val potion = PotionUtils.getPotion(stack)
        if (potion == Potions.EMPTY) return false
        val id = BuiltInRegistries.POTION.getKey(potion) ?: return false
        return id.namespace == "minecraft" && (includeWater || id.path != "water")
    }

    fun blockedOutput(stack: ItemStack) = vanillaPotion(stack, true) || restrictedPotion(stack)

    fun restrictedPotion(stack: ItemStack): Boolean {
        if (stack.item !is PotionItem && !stack.`is`(Items.TIPPED_ARROW)) return false
        val contents = BuiltInRegistries.POTION.wrapAsHolder(PotionUtils.getPotion(stack))
        return vanillaPotion(stack, false) || contents.`is`(potions) ||
            PotionUtils.getMobEffects(stack).any { BuiltInRegistries.MOB_EFFECT.wrapAsHolder(it.effect).`is`(effects) }
    }

    fun blockProjectile(stack: ItemStack) = RootAndRemedy.mode == BrewingMode.STRICT &&
        RootAndRemedy.config.restrictProjectiles.get() && restrictedPotion(stack)

    fun blockTrade(stack: ItemStack) = RootAndRemedy.mode == BrewingMode.STRICT &&
        RootAndRemedy.config.restrictPotionTrades.get() && (restrictedPotion(stack) || stack.`is`(consumables))

    fun loot(stack: ItemStack): ItemStack {
        if (RootAndRemedy.mode != BrewingMode.STRICT || !RootAndRemedy.config.restrictPotionLoot.get() ||
            !restrictedPotion(stack)) return stack
        return ItemStack(if (stack.`is`(Items.TIPPED_ARROW)) Items.ARROW else Items.GLASS_BOTTLE, stack.count)
    }

    fun blockUse(player: Player, stack: ItemStack): Boolean {
        if (RootAndRemedy.mode != BrewingMode.STRICT || !RootAndRemedy.config.restrictConsumption.get()) return false
        if (!stack.`is`(consumables) && (stack.item !is PotionItem || !restrictedPotion(stack))) return false
        player.displayClientMessage(Component.translatable("use.rootandremedy.restricted"), true)
        return true
    }
}

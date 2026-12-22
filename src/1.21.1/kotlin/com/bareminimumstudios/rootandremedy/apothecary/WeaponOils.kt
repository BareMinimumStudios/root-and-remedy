package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.remedyId
import java.util.WeakHashMap
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.EntityTypeTags
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantments

object WeaponOils {
    private val coatable = TagKey.create(Registries.ITEM, remedyId("coatable"))
    private val consecrated = remedyId("consecrated")
    private val insecticidal = remedyId("insecticidal")
    private val fire = remedyId("incendiary")
    private val arrowFire = remedyId("incendiary_arrow")
    private val conflicts = mapOf(
        consecrated to Enchantments.SMITE, insecticidal to Enchantments.BANE_OF_ARTHROPODS,
        fire to Enchantments.FIRE_ASPECT, arrowFire to Enchantments.FLAME
    )
    val effects = conflicts.keys + listOf("poison", "wither", "weakness", "slowness")
        .map(ResourceLocation::withDefaultNamespace)
    private val lastHit = WeakHashMap<ServerPlayer, Long>()

    private fun conflicts(stack: ItemStack, oil: Coating): Boolean {
        val enchantment = conflicts[oil.effect] ?: return false
        return stack.get(DataComponents.ENCHANTMENTS)?.keySet()?.any { it.`is`(enchantment) } == true
    }

    fun apply(player: Player, bottle: ItemStack): InteractionResultHolder<ItemStack> {
        val oil = bottle.get(RemedyComponents.coating) ?: return InteractionResultHolder.fail(bottle)
        val target = player.offhandItem
        val arrows = oil.effect == arrowFire
        val eligible = if (arrows) target.`is`(Items.ARROW) else target.`is`(coatable) && target.count == 1
        if (!eligible || oil.effect !in effects || conflicts(target, oil) || target.has(RemedyComponents.coating)) {
            if (player is ServerPlayer) player.displayClientMessage(Component.translatable("oil.rootandremedy.invalid"), true)
            return InteractionResultHolder.fail(bottle)
        }
        if (player !is ServerPlayer) return InteractionResultHolder.success(bottle)
        if (arrows) {
            val count = minOf(target.count, oil.charges)
            // Use tipped ammunition so vanilla Infinity cannot duplicate a finite coating.
            val dipped = target.transmuteCopy(Items.TIPPED_ARROW, count)
            dipped.set(RemedyComponents.coating, oil.copy(charges = 1))
            target.shrink(count)
            player.inventory.placeItemBackInInventory(dipped)
        } else {
            target.set(RemedyComponents.coating, oil)
        }
        if (!player.isCreative) {
            bottle.shrink(1)
            player.inventory.placeItemBackInInventory(ItemStack(Items.GLASS_BOTTLE))
        }
        return InteractionResultHolder.consume(bottle)
    }

    private fun melee(source: DamageSource): ItemStack? {
        if (!source.`is`(DamageTypes.PLAYER_ATTACK)) return null
        val player = source.directEntity as? ServerPlayer ?: return null
        val stack = player.mainHandItem
        if (!stack.has(RemedyComponents.coating) || !stack.`is`(coatable)) return null
        // Sweeping and multi-target swings resolve several damage calls on the same server tick.
        if (lastHit[player] == player.level().gameTime) return null
        return stack
    }

    private fun applies(target: LivingEntity, oil: Coating) = when (oil.effect) {
        consecrated -> target.type.`is`(EntityTypeTags.SENSITIVE_TO_SMITE)
        insecticidal -> target.type.`is`(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)
        else -> oil.effect in effects && oil.effect != arrowFire
    }

    fun bonus(target: LivingEntity, source: DamageSource): Float {
        val stack = melee(source) ?: return 0f
        val oil = stack.get(RemedyComponents.coating) ?: return 0f
        if (oil.effect != consecrated && oil.effect != insecticidal) return 0f
        return if (applies(target, oil) && !conflicts(stack, oil)) 2.5f * (oil.amplifier + 1) else 0f
    }

    fun hit(target: LivingEntity, source: DamageSource) {
        if (target.level().isClientSide) return
        val arrow = source.directEntity as? AbstractArrow
        if (arrow != null) {
            val ammo = arrow.pickupItemStackOrigin
            val oil = ammo.get(RemedyComponents.coating) ?: return
            if (oil.effect != arrowFire || arrow.weaponItem?.let { conflicts(it, oil) } == true) return
            ammo.remove(RemedyComponents.coating)
            target.igniteForTicks(oil.duration)
            return
        }
        val weapon = melee(source) ?: return
        val oil = weapon.get(RemedyComponents.coating) ?: return
        if (!applies(target, oil) || conflicts(weapon, oil)) return
        val player = source.directEntity as ServerPlayer
        lastHit[player] = player.level().gameTime
        if (oil.charges == 1) weapon.remove(RemedyComponents.coating)
        else weapon.set(RemedyComponents.coating, oil.copy(charges = oil.charges - 1))
        when (oil.effect) {
            fire -> target.igniteForTicks(oil.duration)
            consecrated, insecticidal -> Unit
            else -> BuiltInRegistries.MOB_EFFECT.getHolder(oil.effect).ifPresent {
                target.addEffect(MobEffectInstance(it, oil.duration, oil.amplifier), player)
            }
        }
    }
}

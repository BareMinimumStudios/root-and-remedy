package com.bareminimumstudios.rootandremedy.apothecary

import net.minecraft.util.Prediction
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import java.util.WeakHashMap
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.EntityTypeTags
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantments

object WeaponOils {
    private val coatable = TagKey.create(Registries.ITEM, remedyId("coatable"))
    private val excluded = TagKey.create(Registries.ITEM, remedyId("uncoatable"))
    private fun eligible(stack: ItemStack) = stack.`is`(coatable) && !stack.`is`(excluded) && stack.count == 1
    private val consecrated = remedyId("consecrated")
    private val insecticidal = remedyId("insecticidal")
    private val fire = remedyId("incendiary")
    private val arrowFire = remedyId("incendiary_arrow")
    private val conflicts = mapOf(
        consecrated to Enchantments.SMITE, insecticidal to Enchantments.BANE_OF_ARTHROPODS,
        fire to Enchantments.FIRE_ASPECT, arrowFire to Enchantments.FLAME
    )
    val effects = conflicts.keys + listOf("poison", "wither", "weakness", "slowness")
        .map(Identifier::withDefaultNamespace)
    private val lastHit = WeakHashMap<ServerPlayer, Long>()

    private fun conflicts(stack: ItemStack, oil: Coating): Boolean {
        val enchantment = conflicts[oil.effect] ?: return false
        return stack.get(DataComponents.ENCHANTMENTS)?.keySet()?.any { it.`is`(enchantment) } == true
    }

    fun apply(player: Player, bottle: ItemStack): InteractionResult {
        return applyTo(player, bottle, player.offhandItem, false)
    }

    fun fromCursor(player: Player, bottle: ItemStack, slot: Slot): Boolean {
        val target = slot.item
        if (target.isEmpty || !target.`is`(coatable) && !target.`is`(Items.ARROW)) return false
        // Recipe outputs and other read-only slots must never be modified in place.
        if (!slot.mayPickup(player) || !slot.mayPlace(target)) return true
        if (player is ServerPlayer && player.containerMenu.carried === bottle) {
            applyTo(player, bottle, target, true)
            slot.setChanged()
        }
        return true
    }

    private fun applyTo(player: Player, bottle: ItemStack, target: ItemStack, cursor: Boolean): InteractionResult {
        val oil = bottle.get(RemedyComponents.coating) ?: return InteractionResult.FAIL
        val arrows = oil.effect == arrowFire
        val eligible = if (arrows) target.`is`(Items.ARROW) && !target.`is`(excluded) else eligible(target)
        if (!eligible || oil.effect !in effects || conflicts(target, oil) || target.has(RemedyComponents.coating)) {
            if (player is ServerPlayer) player.sendOverlayMessage(Component.translatable("oil.rootandremedy.invalid"))
            return InteractionResult.FAIL
        }
        if (player !is ServerPlayer) return InteractionResult.SUCCESS
        if (arrows) {
            val count = minOf(target.count, oil.charges)
            // Use tipped ammunition so vanilla Infinity cannot duplicate a finite coating.
            val dipped = target.transmuteCopy(Items.TIPPED_ARROW, count)
            dipped.set(RemedyComponents.coating, oil.copy(charges = 1))
            target.shrink(count)
            player.inventory.placeItemBackInInventory(dipped, Prediction.SERVER_ONLY)
        } else {
            target.set(RemedyComponents.coating, oil)
        }
        if (!player.isCreative) {
            bottle.shrink(1)
            val empty = ItemStack(Items.GLASS_BOTTLE)
            if (cursor && bottle.isEmpty) player.containerMenu.carried = empty
            else player.inventory.placeItemBackInInventory(empty, Prediction.SERVER_ONLY)
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.45f, 0.85f)
        return InteractionResult.CONSUME
    }

    private fun melee(source: DamageSource): ItemStack? {
        if (!source.`is`(DamageTypes.PLAYER_ATTACK)) return null
        val player = source.directEntity as? ServerPlayer ?: return null
        val stack = player.mainHandItem
        if (!stack.has(RemedyComponents.coating) || !eligible(stack)) return null
        // Sweeping and multi-target swings resolve several damage calls on the same server tick.
        val last = lastHit[player]
        if (last != null && player.level().gameTime - last in 0L until RootAndRemedy.config.oilInterval.get().toLong()) return null
        return stack
    }

    private fun applies(target: LivingEntity, oil: Coating) = when (oil.effect) {
        consecrated -> target.type.builtInRegistryHolder().`is`(EntityTypeTags.SENSITIVE_TO_SMITE)
        insecticidal -> target.type.builtInRegistryHolder().`is`(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)
        else -> oil.effect in effects && oil.effect != arrowFire
    }

    fun bonus(target: LivingEntity, source: DamageSource): Float {
        if (target is Player && !RootAndRemedy.config.oilPvp.get()) return 0f
        val stack = melee(source) ?: return 0f
        val oil = stack.get(RemedyComponents.coating) ?: return 0f
        if (oil.effect != consecrated && oil.effect != insecticidal) return 0f
        return if (applies(target, oil) && !conflicts(stack, oil)) RootAndRemedy.config.oilBonusQuarterHearts.get() * 0.5f * (oil.amplifier + 1) else 0f
    }

    fun hit(target: LivingEntity, source: DamageSource) {
        if (target.level().isClientSide || target is Player && !RootAndRemedy.config.oilPvp.get()) return
        val arrow = source.directEntity as? AbstractArrow
        if (arrow != null) {
            val ammo = arrow.pickupItemStackOrigin
            val oil = ammo.get(RemedyComponents.coating) ?: return
            if (target.fireImmune() || ammo.`is`(excluded) || oil.effect != arrowFire || arrow.weaponItem?.let { conflicts(it, oil) } == true) return
            ammo.remove(RemedyComponents.coating)
            target.igniteForTicks(oil.duration)
            return
        }
        val weapon = melee(source) ?: return
        val oil = weapon.get(RemedyComponents.coating) ?: return
        if (!applies(target, oil) || conflicts(weapon, oil)) return
        if ((oil.effect == consecrated || oil.effect == insecticidal) && RootAndRemedy.config.oilBonusQuarterHearts.get() == 0) return
        val player = source.directEntity as ServerPlayer
        val effect = when (oil.effect) {
            fire -> if (target.fireImmune()) return else null
            consecrated, insecticidal -> null
            else -> {
                val type = BuiltInRegistries.MOB_EFFECT.get(oil.effect).orElse(null) ?: return
                val instance = MobEffectInstance(type, oil.duration, oil.amplifier)
                if (!target.canBeAffected(instance)) return
                instance
            }
        }
        lastHit[player] = player.level().gameTime
        if (oil.charges == 1) weapon.remove(RemedyComponents.coating)
        else weapon.set(RemedyComponents.coating, oil.copy(charges = oil.charges - 1))
        if (oil.effect == fire) target.igniteForTicks(oil.duration)
        else if (effect != null) target.addEffect(effect, player)
    }
}

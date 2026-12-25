package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.apothecary.WeaponOils
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import net.minecraft.core.Holder
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.arrow.ThrownTrident
import net.minecraft.world.item.TridentItem
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.EntityHitResult
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Invoker
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import com.llamalad7.mixinextras.sugar.Local
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(ItemStack::class)
abstract class OilWearMixin {
    @Inject(method = ["hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V"],
        at = [At("HEAD")])
    private fun preserveOil(ci: CallbackInfo, @Local(argsOnly = true, ordinal = 0) wear: LocalIntRef) {
        wear.set(WeaponOils.preserve(this as ItemStack, wear.get()))
    }
}

@Mixin(AbstractArrow::class)
interface OilArrowAccess {
    @Invoker("setPierceLevel")
    fun setOilPiercing(level: Byte)
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(AbstractArrow::class)
abstract class OilArrowMixin {
    @Inject(method = ["tick"], at = [At("HEAD")])
    private fun echoOil(ci: CallbackInfo) {
        WeaponOils.echo(this as AbstractArrow)
    }

    // Spend on the returned copy so reloading an airborne trident preserves its last return.
    @ModifyReturnValue(method = ["getPickupItem"], at = [At("RETURN")])
    private fun returnedOil(stack: ItemStack): ItemStack {
        if ((this as AbstractArrow) is ThrownTrident) WeaponOils.consume(stack, "returning")
        return stack
    }

    @Inject(method = ["onHitEntity"], at = [At("HEAD")], cancellable = true)
    private fun pierce(hit: EntityHitResult, ci: CallbackInfo) {
        val target = hit.entity as? LivingEntity ?: return
        val arrow = this as AbstractArrow
        if (WeaponOils.blockEcho(arrow, target)) {
            arrow.discard()
            ci.cancel()
            return
        }
        if (target.level().isClientSide || arrow.pierceLevel > 0) return
        val level = WeaponOils.piercing(arrow, target)
        if (level > 0) (arrow as OilArrowAccess).setOilPiercing(level)
    }
}

@Mixin(ThrownTrident::class)
abstract class OilLoyaltyMixin {
    @ModifyReturnValue(method = ["getLoyaltyFromItem"], at = [At("RETURN")])
    private fun returningOil(original: Byte, stack: ItemStack): Byte =
        if (original > 0) original else WeaponOils.level(stack, "returning").toByte()
}

@Mixin(TridentItem::class)
abstract class OilTridentMixin {
    @WrapOperation(method = ["use", "releaseUsing"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getTridentSpinAttackStrength(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)F")])
    private fun torrentOil(stack: ItemStack, entity: LivingEntity, original: Operation<Float>): Float {
        val vanilla = original.call(stack, entity)
        val strength = WeaponOils.level(stack, "torrent")
        return if (vanilla > 0 || strength == 0) vanilla else 0.75f * (1 + strength)
    }

    @WrapOperation(method = ["releaseUsing"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;startAutoSpinAttack(IFLnet/minecraft/world/item/ItemStack;)V")])
    private fun spendTorrent(player: Player, ticks: Int, damage: Float, stack: ItemStack, original: Operation<Void>) {
        original.call(player, ticks, damage, stack)
        if (player is ServerPlayer) WeaponOils.consume(stack, "torrent")
    }
}

@Mixin(ExperienceOrb::class)
abstract class OilRepairMixin {
    @ModifyReturnValue(method = ["repairPlayerItems"], at = [At("RETURN")])
    private fun repairOil(remaining: Int, player: ServerPlayer): Int = WeaponOils.repair(player, remaining)
}

@Mixin(EnchantedCountIncreaseFunction::class)
abstract class OilLootMixin {
    @WrapOperation(method = ["run"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I")])
    private fun fortuneOil(enchantment: Holder<Enchantment>, attacker: LivingEntity, original: Operation<Int>,
                          @Local(argsOnly = true) context: LootContext): Int {
        val vanilla = original.call(enchantment, attacker)
        if (vanilla != 0 || !enchantment.`is`(Enchantments.LOOTING)) return vanilla
        val source = context.getOptional(LootContextParams.DAMAGE_SOURCE) ?: return vanilla
        val target = context.getOptional(LootContextParams.THIS_ENTITY) as? LivingEntity ?: return vanilla
        if (source.directEntity !== attacker || target.isAlive) return vanilla
        return WeaponOils.fortune(target, source)
    }
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(LivingEntity::class)
abstract class OilArmorMixin {
    @ModifyReturnValue(method = ["getDamageAfterArmorAbsorb"], at = [At("RETURN")])
    private fun sunderOil(reduced: Float, source: DamageSource, amount: Float) =
        WeaponOils.armor(this as LivingEntity, source, amount, reduced)
}

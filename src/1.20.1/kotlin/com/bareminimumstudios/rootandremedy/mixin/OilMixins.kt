package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.WeaponOils
import com.bareminimumstudios.rootandremedy.legacy.*
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.llamalad7.mixinextras.sugar.Local
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.ExperienceOrb
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.AbstractArrow
import net.minecraft.world.entity.projectile.Arrow
import net.minecraft.world.entity.projectile.ThrownTrident
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TridentItem
import net.minecraft.world.level.storage.loot.LootContext
import net.minecraft.world.level.storage.loot.functions.LootingEnchantFunction
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.EntityHitResult
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Unique
import org.spongepowered.asm.mixin.gen.Invoker
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(ItemStack::class)
abstract class OilWearMixin {
    @Inject(method = ["hurtAndBreak"],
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
abstract class OilArrowMixin : LegacyArrow {
    @Unique override var remedyAmmo = ItemStack.EMPTY
    @Unique override var remedyWeapon: ItemStack? = null

    @Inject(method = ["addAdditionalSaveData"], at = [At("TAIL")])
    private fun saveOil(tag: CompoundTag, ci: CallbackInfo) {
        if (!remedyAmmo.isEmpty) tag.put("rootandremedy:ammo", remedyAmmo.save(CompoundTag()))
        remedyWeapon?.let { tag.put("rootandremedy:weapon", it.save(CompoundTag())) }
    }

    @Inject(method = ["readAdditionalSaveData"], at = [At("TAIL")])
    private fun readOil(tag: CompoundTag, ci: CallbackInfo) {
        remedyAmmo = ItemStack.of(tag.getCompound("rootandremedy:ammo"))
        if (tag.contains("rootandremedy:weapon")) remedyWeapon = ItemStack.of(tag.getCompound("rootandremedy:weapon"))
    }

    @Inject(method = ["tick"], at = [At("HEAD")])
    private fun echoOil(ci: CallbackInfo) {
        WeaponOils.echo(this as AbstractArrow)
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

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(Arrow::class)
abstract class ArrowStackMixin {
    @Inject(method = ["setEffectsFromItem"], at = [At("HEAD")])
    private fun rememberArrow(stack: ItemStack, ci: CallbackInfo) {
        val arrow = this as Arrow
        val data = this as LegacyArrow
        data.remedyAmmo = stack.copyWithCount(1)
        if (!stack.has(RemedyComponents.coating)) return
        val shooter = arrow.owner as? LivingEntity
        data.remedyWeapon = shooter?.useItem?.takeUnless { it.isEmpty }?.copy()
            ?: shooter?.mainHandItem?.copy()
    }

    @ModifyReturnValue(method = ["getPickupItem"], at = [At("RETURN")])
    private fun recoverArrow(original: ItemStack): ItemStack {
        val stack = (this as LegacyArrow).remedyAmmo
        return if (stack.has(RemedyComponents.coating)) stack.copy() else original
    }
}

@Mixin(ThrownTrident::class)
abstract class OilLoyaltyMixin {
    @ModifyReturnValue(method = ["getPickupItem"], at = [At("RETURN")])
    private fun returnedOil(stack: ItemStack): ItemStack {
        WeaponOils.consume(stack, "returning")
        return stack
    }

    @WrapOperation(method = ["<init>", "readAdditionalSaveData"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getLoyalty(Lnet/minecraft/world/item/ItemStack;)I")])
    private fun returningOil(stack: ItemStack, original: Operation<Int>): Int =
        maxOf(original.call(stack), WeaponOils.level(stack, "returning"))
}

@Mixin(TridentItem::class)
abstract class OilTridentMixin {
    @WrapOperation(method = ["use", "releaseUsing"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getRiptide(Lnet/minecraft/world/item/ItemStack;)I")])
    private fun torrentOil(stack: ItemStack, original: Operation<Int>): Int =
        maxOf(original.call(stack), WeaponOils.level(stack, "torrent"))

    @Inject(method = ["releaseUsing"], at = [At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;startAutoSpinAttack(I)V")])
    private fun spendTorrent(ci: CallbackInfo, @Local(argsOnly = true) stack: ItemStack,
                             @Local(argsOnly = true) entity: LivingEntity) {
        if (entity is ServerPlayer) WeaponOils.consume(stack, "torrent")
    }
}

@Mixin(ExperienceOrb::class)
abstract class OilRepairMixin {
    @ModifyReturnValue(method = ["repairPlayerItems"], at = [At("RETURN")])
    private fun repairOil(remaining: Int, player: Player): Int =
        if (player is ServerPlayer) WeaponOils.repair(player, remaining) else remaining
}

@Mixin(LootingEnchantFunction::class)
abstract class OilLootMixin {
    // Forge routes the enchantment check through the loot context.
    @ModifyExpressionValue(method = ["run"], at = [
        At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getMobLooting(Lnet/minecraft/world/entity/LivingEntity;)I"),
        At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootContext;getLootingModifier()I", remap = false)
    ])
    private fun fortuneOil(vanilla: Int, @Local(argsOnly = true) context: LootContext): Int {
        val attacker = context.getParamOrNull(LootContextParams.KILLER_ENTITY) as? LivingEntity ?: return vanilla
        if (vanilla != 0) return vanilla
        val source = context.getParamOrNull(LootContextParams.DAMAGE_SOURCE) ?: return vanilla
        val target = context.getParamOrNull(LootContextParams.THIS_ENTITY) as? LivingEntity ?: return vanilla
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

package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.compat.BrewingRestrictions
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Witch
import net.minecraft.world.entity.projectile.arrow.Arrow
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.trading.MerchantOffer
import net.minecraft.world.level.storage.loot.functions.SetPotionFunction
import net.minecraft.world.phys.HitResult
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(Arrow::class)
abstract class RestrictedArrowMixin {
    @Inject(method = ["doPostHurtEffects"], at = [At("HEAD")], cancellable = true)
    private fun remedyArrow(target: LivingEntity, ci: CallbackInfo) {
        if (BrewingRestrictions.blockProjectile((this as Arrow).pickupItemStackOrigin)) ci.cancel()
    }
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(AbstractThrownPotion::class)
abstract class RestrictedThrowMixin {
    @Inject(method = ["onHit"], at = [At("HEAD")], cancellable = true)
    private fun remedyImpact(hit: HitResult, ci: CallbackInfo) {
        val projectile = this as AbstractThrownPotion
        if (BrewingRestrictions.blockProjectile(projectile.item)) {
            projectile.discard()
            ci.cancel()
        }
    }
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(MerchantOffer::class)
abstract class RestrictedTradeMixin {
    @ModifyReturnValue(method = ["isOutOfStock"], at = [At("RETURN")])
    private fun remedyStock(soldOut: Boolean) = soldOut || BrewingRestrictions.blockTrade((this as MerchantOffer).result)
}

@Mixin(SetPotionFunction::class)
abstract class RestrictedLootMixin {
    @ModifyReturnValue(method = ["run"], at = [At("RETURN")])
    private fun remedyPotionLoot(stack: ItemStack) = BrewingRestrictions.loot(stack)
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(Entity::class)
abstract class WitchDropMixin {
    // A witch killed while drinking can drop its held potion outside the loot table.
    @ModifyExpressionValue(
        method = ["spawnAtLocation(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/entity/item/ItemEntity;"],
        at = [At(value = "NEW", target = "net/minecraft/world/entity/item/ItemEntity")]
    )
    private fun remedyWitchDrop(drop: ItemEntity): ItemEntity {
        if ((this as Entity) is Witch) {
            val replacement = BrewingRestrictions.loot(drop.item)
            if (replacement !== drop.item) drop.item = replacement
        }
        return drop
    }
}

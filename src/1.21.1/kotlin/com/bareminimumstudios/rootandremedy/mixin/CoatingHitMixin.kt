package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.apothecary.WeaponOils
import com.llamalad7.mixinextras.sugar.Local
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.LivingEntity
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(LivingEntity::class)
abstract class CoatingHitMixin {
    @Inject(method = ["hurt"], at = [At("HEAD")])
    private fun remedyBonus(
        source: DamageSource, amount: Float, result: CallbackInfoReturnable<Boolean>,
        @Local(argsOnly = true) damage: LocalFloatRef
    ) {
        if (amount > 0) damage.set(amount + WeaponOils.bonus(this as LivingEntity, source))
    }

    @Inject(method = ["hurt"], at = [At("RETURN")])
    private fun remedyHit(source: DamageSource, amount: Float, result: CallbackInfoReturnable<Boolean>) {
        if (amount > 0 && result.returnValue) WeaponOils.hit(this as LivingEntity, source)
    }
}

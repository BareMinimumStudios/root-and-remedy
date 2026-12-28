package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.*
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.BeeSettlement
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.AgeableMob
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.animal.Animal
import net.minecraft.world.entity.animal.Bee
import net.minecraft.world.entity.player.Player
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(Animal::class)
abstract class BeeSettlementMixin {
    @Inject(method = ["finalizeSpawnChildFromBreeding"], at = [At("HEAD")])
    private fun remedyMarkOffspring(level: ServerLevel, partner: Animal, child: AgeableMob?, info: CallbackInfo) {
        if (child is Bee) BeeSettlement.markOffspring(child)
    }

    @Inject(method = ["mobInteract"], at = [At("HEAD")], cancellable = true)
    private fun remedyOfferFlower(player: Player, hand: InteractionHand, result: CallbackInfoReturnable<InteractionResult>) {
        val bee = this as? Bee ?: return
        if (!player.isShiftKeyDown || !bee.isFood(player.getItemInHand(hand))) return
        if (BeeSettlement.offer(bee, player, hand)) result.returnValue = InteractionResult.sidedSuccess(bee.level().isClientSide)
    }
}


@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(LivingEntity::class)
abstract class BeeSizeMixin {
    @ModifyReturnValue(method = ["getScale"], at = [At("RETURN")])
    private fun remedySize(scale: Float) =
        if ((this as LivingEntity).type == EntityType.BEE) scale * RootAndRemedy.config.beeSize.get() / 100f else scale
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(Player::class)
abstract class CoffeeSpeedMixin {
    @ModifyReturnValue(method = ["getDestroySpeed"], at = [At("RETURN")])
    private fun remedySpeed(speed: Float): Float {
        val effect = BuiltInRegistries.MOB_EFFECT.get(remedyId("caffeinated")) ?: return speed
        val active = (this as Player).getEffect(effect) ?: return speed
        val roast = Coffee.entries.getOrNull(active.amplifier) ?: return speed
        return speed * (1f + Caffeinated.speed(roast) / 100f)
    }
}

package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.BeeSettlement
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.AgeableMob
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
@Mixin(Bee::class)
abstract class BeeSizeMixin {
    @Inject(method = ["tick"], at = [At("HEAD")])
    private fun remedySize(info: CallbackInfo) {
        val bee = this as Bee
        if (bee.level().isClientSide || bee.type != EntityType.BEE || bee.tickCount > 1 && bee.tickCount % 40 != 0) return
        val scale = bee.getAttribute(Attributes.SCALE) ?: return
        val fraction = RootAndRemedy.config.beeSize.get() / 100.0
        val id = remedyId("bee_size")
        val old = scale.getModifier(id)
        if (fraction == 1.0) {
            if (old != null) scale.removeModifier(id)
        } else if (old?.amount != fraction - 1.0) {
            scale.addOrUpdateTransientModifier(AttributeModifier(id, fraction - 1.0,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL))
        }
    }
}

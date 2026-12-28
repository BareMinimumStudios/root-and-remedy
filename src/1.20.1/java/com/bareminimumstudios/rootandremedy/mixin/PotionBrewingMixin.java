package com.bareminimumstudios.rootandremedy.mixin;

import com.bareminimumstudios.rootandremedy.BrewingMode;
import com.bareminimumstudios.rootandremedy.RootAndRemedy;
import com.bareminimumstudios.rootandremedy.compat.BrewingRestrictions;
import com.bareminimumstudios.rootandremedy.compat.CoffeeBeans;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PotionBrewing.class)
abstract class PotionBrewingMixin {
    @Inject(method = "isIngredient", at = @At("RETURN"), cancellable = true)
    private static void remedyIngredient(ItemStack input, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValue()) return;
        var alias = CoffeeBeans.INSTANCE.reagent(input);
        if (alias != input) result.setReturnValue(PotionBrewing.isIngredient(alias));
    }

    @Inject(method = "mix", at = @At("RETURN"), cancellable = true)
    private static void remedyFilter(ItemStack reagent, ItemStack input, CallbackInfoReturnable<ItemStack> result) {
        if (result.getReturnValue() == input) {
            var alias = CoffeeBeans.INSTANCE.reagent(reagent);
            if (alias != reagent) result.setReturnValue(PotionBrewing.mix(alias, input));
        }
        if (RootAndRemedy.INSTANCE.getMode() == BrewingMode.STRICT && BrewingRestrictions.INSTANCE.blockedOutput(result.getReturnValue()))
            result.setReturnValue(input);
    }

    @Inject(method = "hasMix", at = @At("RETURN"), cancellable = true)
    private static void remedyCanBrew(ItemStack input, ItemStack reagent, CallbackInfoReturnable<Boolean> result) {
        var alias = CoffeeBeans.INSTANCE.reagent(reagent);
        if (!result.getReturnValue() && alias != reagent) result.setReturnValue(PotionBrewing.hasMix(input, alias));
        if (result.getReturnValue() && RootAndRemedy.INSTANCE.getMode() == BrewingMode.STRICT &&
                input.getItem() instanceof PotionItem && PotionBrewing.mix(reagent, input) == input)
            result.setReturnValue(false);
    }
}

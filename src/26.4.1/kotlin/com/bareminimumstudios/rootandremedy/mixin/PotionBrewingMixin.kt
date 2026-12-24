package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.BrewingMode
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.BrewingRestrictions
import com.bareminimumstudios.rootandremedy.compat.CoffeeBeans
import net.minecraft.world.item.PotionItem
import net.minecraft.world.item.crafting.BrewingInput
import net.minecraft.world.item.crafting.BrewingRecipe
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(BrewingRecipe::class)
abstract class PotionBrewingMixin {
    @Inject(
        method = ["matches(Lnet/minecraft/world/item/crafting/BrewingInput;)Z"],
        at = [At("RETURN")], cancellable = true
    )
    private fun remedyCanBrew(input: BrewingInput, result: CallbackInfoReturnable<Boolean>) {
        val recipe = this as BrewingRecipe
        if (!result.returnValue) {
            val alias = CoffeeBeans.reagent(input.reagent())
            if (alias === input.reagent()) return
            result.returnValue = recipe.matches(BrewingInput(input.input(), alias))
            return
        }
        if (RootAndRemedy.mode == BrewingMode.STRICT && input.input().item is PotionItem &&
            BrewingRestrictions.restrictedPotion(recipe.assemble(input))) result.returnValue = false
    }
}

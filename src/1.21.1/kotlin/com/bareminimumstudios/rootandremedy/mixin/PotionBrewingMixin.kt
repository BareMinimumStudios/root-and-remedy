package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.BrewingMode
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PotionItem
import net.minecraft.world.item.alchemy.PotionBrewing
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(PotionBrewing::class)
abstract class PotionBrewingMixin {
    @Inject(method = ["mix"], at = [At("RETURN")], cancellable = true)
    private fun remedyFilter(reagent: ItemStack, input: ItemStack, result: CallbackInfoReturnable<ItemStack>) {
        if (RootAndRemedy.mode != BrewingMode.STRICT || result.returnValue.item !is PotionItem) return
        val potion = result.returnValue.get(DataComponents.POTION_CONTENTS)?.potion()?.orElse(null) ?: return
        if (potion.`is`(TagKey.create(Registries.POTION, remedyId("restricted_potions")))) result.returnValue = input
    }

    @Inject(method = ["hasMix"], at = [At("RETURN")], cancellable = true)
    private fun remedyCanBrew(input: ItemStack, reagent: ItemStack, result: CallbackInfoReturnable<Boolean>) {
        if (!result.returnValue || RootAndRemedy.mode != BrewingMode.STRICT || input.item !is PotionItem) return
        if ((this as PotionBrewing).mix(reagent, input) === input) result.returnValue = false
    }
}

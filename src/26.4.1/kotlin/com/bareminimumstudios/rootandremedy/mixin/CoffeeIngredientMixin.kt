package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

// Only a filled single serving may stand in for a partner drink. A tag on the
// vessel would also match empty cups, unrelated teas and multi-serving pots.
@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(Ingredient::class)
abstract class CoffeeIngredientMixin {
    @Inject(method = ["test(Lnet/minecraft/world/item/ItemStack;)Z"], at = [At("RETURN")], cancellable = true)
    private fun acceptCoffee(stack: ItemStack?, result: CallbackInfoReturnable<Boolean>) {
        if (result.returnValue || stack == null || stack.isEmpty) return
        val batch = stack.get(RemedyComponents.batch) ?: return
        if (!RootAndRemedy.config.shareCoffee.get() || batch.quality < Quality.STANDARD || !TeaBlend.cup(stack) || !TeaBlend.isCoffee(batch.recipe)) return
        val name = batch.recipe.path
        if (name != "coffee" && name != "dark_coffee" && name != "milk_coffee") return
        for (choice in (this as Ingredient).items().map { ItemStack(it) }.toList()) {
            val id = BuiltInRegistries.ITEM.getKey(choice.item)
            if (id.path == name && (id.namespace == "rusticdelight" || id.namespace == "farmersdelight" || id.namespace == "farmersrespite")) {
                result.returnValue = true
                return
            }
        }
    }
}

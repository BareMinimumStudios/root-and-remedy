package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.mojang.serialization.JsonOps
import net.minecraft.core.HolderLookup
import net.minecraft.world.item.crafting.RecipeManager
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

// The static registries still expose the previous tags while datapacks are loading.
@Mixin(RecipeManager::class)
abstract class RecipeLookupMixin {
    @Inject(method = ["<init>"], at = [At("RETURN")])
    private fun remedyLookup(provider: HolderLookup.Provider, callback: CallbackInfo) {
        RootAndRemedy.recipeOps = provider.createSerializationContext(JsonOps.INSTANCE)
    }
}

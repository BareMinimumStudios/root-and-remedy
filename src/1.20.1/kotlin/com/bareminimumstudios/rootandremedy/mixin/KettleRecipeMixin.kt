package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.CoffeeRecipes
import com.bareminimumstudios.rootandremedy.compat.FilmRecipes
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.google.gson.JsonElement
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.crafting.RecipeManager
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(RecipeManager::class)
abstract class KettleRecipeMixin {
    // Preserve the pack's duration, effect and costs, including edits made by other recipe mods.
    @WrapOperation(
        method = ["apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V"],
        at = [At(value = "INVOKE", ordinal = 0, target = "Ljava/util/Map;entrySet()Ljava/util/Set;")]
    )
    private fun remedyKettle(
        input: Map<ResourceLocation, JsonElement>,
        original: Operation<Set<Map.Entry<ResourceLocation, JsonElement>>>
    ): Set<Map.Entry<ResourceLocation, JsonElement>> {
        val recipes = FilmRecipes.apply(CoffeeRecipes.apply(input))
        val id = remedyId("kettle_brewing/lavender_tea")
        if (!RootAndRemedy.mode.integrated || id in recipes) return original.call(recipes)
        val tea = recipes[ResourceLocation("herbalbrews:kettle_brewing/lavender_tea")]
            ?.takeIf { it.isJsonObject }?.asJsonObject ?: return original.call(recipes)
        if (tea.get("type")?.asString != "herbalbrews:kettle_brewing") return original.call(recipes)
        val copy = tea.deepCopy()
        val ingredients = copy.get("ingredients")?.takeIf { it.isJsonArray }?.asJsonArray ?: return original.call(recipes)
        val blossom = ingredients.firstOrNull {
            it.isJsonObject && it.asJsonObject.get("item")?.asString == "herbalbrews:lavender_blossom"
        } ?: return original.call(recipes)
        blossom.asJsonObject.addProperty("item", "rootandremedy:lavender")
        return original.call(recipes + (id to copy))
    }
}

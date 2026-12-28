package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.Reagent
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation

object FilmRecipes {
    // Keep Exposure's own serializer, film tags and result so developed photos retain their data.
    fun apply(input: Map<ResourceLocation, JsonElement>): Map<ResourceLocation, JsonElement> {
        val film = input[ResourceLocation.parse("exposure:color_film_developing")]?.asJsonObject ?: return input
        if (film.get("type")?.asString != "exposure:film_developing") return input
        val edits = mutableMapOf<ResourceLocation, JsonElement>()
        val config = RootAndRemedy.config
        val original = film.getAsJsonArray("ingredients") ?: return input
        if (config.exposureDeveloping.get() && original.size() == 3) {
            val alternatives = JsonArray()
            for (ingredient in original) {
                val options = if (ingredient.isJsonArray) ingredient.asJsonArray.toList() else listOf(ingredient)
                val potion = options.singleOrNull()?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.getAsJsonObject("components")?.getAsJsonObject("minecraft:potion_contents")?.get("potion")?.asString
                val match = Reagent.entries.firstOrNull { it.enabled && potion == "minecraft:${it.potion}" }
                if (match == null) alternatives.add(ingredient)
                else alternatives.add(JsonObject().apply { addProperty("item", remedyId(match.id).toString()) })
            }
            if (alternatives != original) edits[remedyId("develop_color_film")] = film.deepCopy().apply {
                add("ingredients", alternatives)
            }
        }

        // Use the installed assembly line's fluid components and volume, including pack overrides.
        val assembly = input[ResourceLocation.parse("create:sequenced_assembly/color_film_developing")]?.asJsonObject
        if (config.createTinctureDraining.get() &&
            BuiltInRegistries.RECIPE_SERIALIZER.containsKey(ResourceLocation.parse("create:emptying")) &&
            assembly?.get("type")?.asString == "create:sequenced_assembly") {
            for (step in assembly.getAsJsonArray("sequence") ?: JsonArray()) {
                if (step.asJsonObject.get("type")?.asString != "create:filling") continue
                val fluid = step.asJsonObject.getAsJsonArray("ingredients")?.map { it.asJsonObject }
                    ?.firstOrNull { it.get("fluid")?.asString == "create:potion" } ?: continue
                val components = fluid.getAsJsonObject("components") ?: continue
                val potion = components.getAsJsonObject("minecraft:potion_contents")?.get("potion")?.asString
                val match = Reagent.entries.firstOrNull { it.enabled && potion == "minecraft:${it.potion}" } ?: continue
                val volume = fluid.get("amount")?.asInt?.takeIf { it > 0 } ?: continue
                edits[remedyId("emptying/${match.id}")] = JsonObject().apply {
                    addProperty("type", "create:emptying")
                    add("ingredients", JsonArray().apply {
                        add(JsonObject().apply { addProperty("item", remedyId(match.id).toString()) })
                    })
                    add("results", JsonArray().apply {
                        add(JsonObject().apply { addProperty("id", "minecraft:glass_bottle") })
                        add(JsonObject().apply {
                            addProperty("id", "create:potion")
                            addProperty("amount", volume)
                            add("components", components.deepCopy())
                        })
                    })
                }
            }
        }
        return if (edits.isEmpty()) input else edits + input
    }
}

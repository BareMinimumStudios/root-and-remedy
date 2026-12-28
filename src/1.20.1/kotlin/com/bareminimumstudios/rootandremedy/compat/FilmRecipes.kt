package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.Reagent
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.TagParser
import net.minecraft.resources.ResourceLocation

object FilmRecipes {
    // Keep Exposure's own serializer, film tags and result so developed photos retain their data.
    fun apply(input: Map<ResourceLocation, JsonElement>): Map<ResourceLocation, JsonElement> {
        val film = input[ResourceLocation("exposure:color_film_developing")]?.asJsonObject ?: return input
        if (film.get("type")?.asString != "exposure:film_developing") return input
        val edits = mutableMapOf<ResourceLocation, JsonElement>()
        val config = RootAndRemedy.config
        val original = film.getAsJsonArray("ingredients") ?: return input
        if (config.exposureDeveloping.get() && original.size() == 3) {
            val alternatives = JsonArray()
            for (ingredient in original) {
                val options = when {
                    ingredient.isJsonArray -> ingredient.asJsonArray.toList()
                    ingredient.isJsonObject && ingredient.asJsonObject.has("ingredients") ->
                        ingredient.asJsonObject.getAsJsonArray("ingredients").toList()
                    else -> listOf(ingredient)
                }
                val potions = options.map { option ->
                    option.takeIf { it.isJsonObject }?.asJsonObject?.get("nbt")?.let { nbt ->
                        if (nbt.isJsonObject) nbt.asJsonObject.get("Potion")?.asString
                        else if (nbt.isJsonPrimitive) runCatching { TagParser.parseTag(nbt.asString).getString("Potion") }.getOrNull()
                        else null
                    }?.removePrefix("minecraft:")
                }
                val match = Reagent.entries.firstOrNull { it.enabled && potions.isNotEmpty() && potions.all { key -> key == it.potion } }
                if (match == null) alternatives.add(ingredient)
                else alternatives.add(JsonObject().apply { addProperty("item", remedyId(match.id).toString()) })
            }
            if (alternatives != original) edits[remedyId("develop_color_film")] = film.deepCopy().apply {
                add("ingredients", alternatives)
            }
        }

        // Use the installed assembly line's fluid components and volume, including pack overrides.
        val assembly = input[ResourceLocation("create:sequenced_assembly/color_film_developing")]?.asJsonObject
        if (config.createTinctureDraining.get() &&
            BuiltInRegistries.RECIPE_SERIALIZER.containsKey(ResourceLocation("create:emptying")) &&
            assembly?.get("type")?.asString == "create:sequenced_assembly") {
            for (step in assembly.getAsJsonArray("sequence") ?: JsonArray()) {
                if (step.asJsonObject.get("type")?.asString != "create:filling") continue
                val fluid = step.asJsonObject.getAsJsonArray("ingredients")?.map { it.asJsonObject }
                    ?.firstOrNull { it.get("fluid")?.asString == "create:potion" } ?: continue
                val nbt = fluid.getAsJsonObject("nbt") ?: continue
                val potion = nbt.get("Potion")?.asString
                val match = Reagent.entries.firstOrNull { it.enabled && potion == "minecraft:${it.potion}" } ?: continue
                val volume = fluid.get("amount")?.asInt?.takeIf { it > 0 } ?: continue
                edits[remedyId("emptying/${match.id}")] = JsonObject().apply {
                    addProperty("type", "create:emptying")
                    add("ingredients", JsonArray().apply {
                        add(JsonObject().apply { addProperty("item", remedyId(match.id).toString()) })
                    })
                    add("results", JsonArray().apply {
                        add(JsonObject().apply { addProperty("item", "minecraft:glass_bottle") })
                        add(JsonObject().apply {
                            addProperty("fluid", "create:potion")
                            addProperty("amount", volume)
                            add("nbt", nbt.deepCopy())
                        })
                    })
                }
            }
        }
        return if (edits.isEmpty()) input else edits + input
    }
}

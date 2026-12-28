package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import net.minecraft.resources.ResourceLocation

object CoffeeRecipes {
    private val pulp = remedyId("pulp_coffee_cherry")
    private val herbalPlant = ResourceLocation("herbalbrews:coffee_beans_from_plant")
    private val bag = ResourceLocation("rusticdelight:coffee_beans_from_coffee_beans_bag")
    private val cutting = ResourceLocation("rusticdelight:cutting/wild_coffee")
    private val rawInputs = setOf(
        "herbalbrews:kettle_brewing/coffee", "rusticdelight:coffee_beans_bag_from_coffee_beans",
        "rusticdelight:roasted_coffee_beans", "rusticdelight:roasted_coffee_beans_from_campfire_cooking",
        "rusticdelight:roasted_coffee_beans_from_smoking"
    ).map(::ResourceLocation)

    fun apply(recipes: Map<ResourceLocation, JsonElement>): Map<ResourceLocation, JsonElement> {
        val raw = CoffeeBeans.preferredRaw
        val gold = CoffeeBeans.preferredGold
        val edits = mutableMapOf<ResourceLocation, JsonElement>()
        fun edit(id: ResourceLocation, change: (JsonObject) -> Unit) {
            val original = recipes[id]?.takeIf { it.isJsonObject }?.asJsonObject ?: return
            val copy = original.deepCopy()
            change(copy)
            if (copy != original) edits[id] = copy
        }
        for (id in recipes.keys) {
            if (id.namespace == "ubesdelight" && RootAndRemedy.config.shareGinger.get()) {
                fun ginger(value: JsonElement?) {
                    if (value == null) return
                    if (value.isJsonArray) value.asJsonArray.forEach(::ginger)
                    if (!value.isJsonObject) return
                    val obj = value.asJsonObject
                    if (obj.get("item")?.takeIf { it.isJsonPrimitive }?.asString == "ubesdelight:ginger") {
                        obj.remove("item")
                        obj.addProperty("tag", "c:crops/ginger")
                    } else obj.entrySet().forEach { ginger(it.value) }
                }
                edit(id) { recipe ->
                    for (field in listOf("ingredients", "ingredient", "key")) ginger(recipe.get(field))
                }
            }
            if (id.namespace != "rusticdelight" || !id.path.startsWith("cooking/") || !RootAndRemedy.config.adaptRoasts.get()) continue
            edit(id) { recipe ->
                val ingredients = recipe.get("ingredients")?.takeIf { it.isJsonArray }?.asJsonArray ?: return@edit
                for (entry in ingredients) {
                    if (!entry.isJsonObject) continue
                    val input = entry.asJsonObject
                    if (input.get("tag")?.takeIf { it.isJsonPrimitive }?.asString != "rusticdelight:coffee_ingredients") continue
                    input.remove("tag")
                    input.addProperty("item", remedyId(if (id.path == "cooking/dark_coffee") "dark_roast" else "roasted_coffee").toString())
                }
            }
        }
        if (raw != null) {
            for (id in listOf(pulp, herbalPlant, bag, cutting)) edit(id) {
                replaceOutput(it.get("result"), setOf(CoffeeBeans.raw, CoffeeBeans.herbal, CoffeeBeans.rustic), raw)
            }
            for (id in rawInputs) edit(id, ::shareInputs)
            // Both dye recipes cost one bean. Keep their inputs distinct when both mods are present.
            val brown = ResourceLocation("herbalbrews:brown_dye_from_coffee_beans")
            val yellow = ResourceLocation("rusticdelight:yellow_dye_from_coffee_beans")
            if (brown in recipes && yellow in recipes) {
                val dye = if (raw == CoffeeBeans.rustic) yellow else brown
                edit(dye) { replaceInput(it.get("ingredients"), raw) }
            } else {
                edit(brown, ::shareInputs)
                edit(yellow, ::shareInputs)
            }
        }
        if (gold == CoffeeBeans.rusticGold) {
            edit(CoffeeBeans.golden) { replaceOutput(it.get("result"), setOf(CoffeeBeans.golden), gold) }
        }
        if (raw != null && gold != CoffeeBeans.golden) edit(CoffeeBeans.rusticGold, ::shareInputs)
        // Suppress the shortcut only when both golden recipes are present and still make beans.
        fun makes(id: ResourceLocation): Boolean {
            val result = recipes[id]?.takeIf { it.isJsonObject }?.asJsonObject?.get("result")
            return result?.takeIf { it.isJsonObject }?.asJsonObject?.get("item")
                ?.takeIf { it.isJsonPrimitive }?.asString == id.toString()
        }
        val suppressRustic = gold == CoffeeBeans.golden && makes(CoffeeBeans.rusticGold) && makes(CoffeeBeans.golden)
        if (edits.isEmpty() && !suppressRustic) return recipes
        return recipes.toMutableMap().apply {
            putAll(edits)
            if (suppressRustic) remove(CoffeeBeans.rusticGold)
        }
    }

    private fun shareInputs(recipe: JsonObject) {
        for (field in listOf("ingredient", "ingredients", "key")) replaceInput(recipe.get(field))
    }

    private fun replaceInput(value: JsonElement?, exact: ResourceLocation? = null) {
        if (value == null) return
        if (value.isJsonArray) value.asJsonArray.forEach { replaceInput(it, exact) }
        if (!value.isJsonObject) return
        val obj = value.asJsonObject
        val item = obj.get("item")?.takeIf { it.isJsonPrimitive }?.asString
        if (item == CoffeeBeans.rustic.toString() || item == CoffeeBeans.herbal.toString()) {
            obj.remove("item")
            if (exact == null) obj.addProperty("tag", "c:herbs/coffee_beans")
            else obj.addProperty("item", exact.toString())
        } else obj.entrySet().forEach { replaceInput(it.value, exact) }
    }

    private fun replaceOutput(value: JsonElement?, allowed: Set<ResourceLocation>, target: ResourceLocation) {
        if (value == null) return
        if (value.isJsonArray) value.asJsonArray.forEach { replaceOutput(it, allowed, target) }
        if (!value.isJsonObject) return
        val obj = value.asJsonObject
        val id = obj.get("item")?.takeIf { it.isJsonPrimitive }?.asString
        if (allowed.any { it.toString() == id }) obj.addProperty("item", target.toString())
        replaceOutput(obj.get("item"), allowed, target)
    }
}

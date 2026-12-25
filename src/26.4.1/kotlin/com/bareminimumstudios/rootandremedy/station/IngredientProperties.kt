package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.minecraft.resources.FileToIdConverter
import net.minecraft.util.ExtraCodecs
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.google.gson.JsonElement
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient

data class IngredientProperties(val ingredient: Ingredient, val dryTicks: Int, val strokes: Int, val priority: Int) {
    companion object {
        private val codec = RecordCodecBuilder.create<IngredientProperties> { builder ->
            builder.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(IngredientProperties::ingredient),
                Codec.intRange(0, 72000).optionalFieldOf("dry_ticks", 0).forGetter(IngredientProperties::dryTicks),
                Codec.intRange(0, 12).optionalFieldOf("strokes_per_stage", 0).forGetter(IngredientProperties::strokes),
                Codec.intRange(0, 100).optionalFieldOf("priority", 0).forGetter(IngredientProperties::priority)
            ).apply(builder, ::IngredientProperties)
        }
        @Volatile private var rules = emptyList<IngredientProperties>()

        fun examples() = rules.asSequence().flatMap { it.ingredient.items().map { item -> ItemStack(item) }.toList().asSequence() }
            .distinctBy { it.item }.mapNotNull { stack -> find(stack)?.let { stack to it } }

        fun find(stack: ItemStack): IngredientProperties? {
            if (stack.isEmpty || stack.has(RemedyComponents.ground) || stack.has(RemedyComponents.batch)) return null
            if (!IngredientBridge.accepts(stack)) return null
            return rules.firstOrNull { it.ingredient.test(stack) }
        }
    }

    open class Loader : SimpleJsonResourceReloadListener<JsonElement>(ExtraCodecs.JSON, FileToIdConverter.json("rootandremedy/ingredient")) {
        override fun apply(files: Map<Identifier, JsonElement>, manager: ResourceManager, profiler: ProfilerFiller) {
            rules = files.toSortedMap().map { (id, json) ->
                val rule = codec.parse(RootAndRemedy.recipeOps, json).getOrThrow { IllegalArgumentException("$id: $it") }
                require(rule.strokes != 1) { "$id needs at least two strokes per stage" }
                rule
            }.sortedByDescending { it.priority }
        }
    }
}

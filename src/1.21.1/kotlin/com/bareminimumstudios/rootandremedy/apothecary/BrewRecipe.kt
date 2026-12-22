package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.mojang.serialization.Codec
import com.mojang.serialization.JsonOps
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient

data class Addition(
    val ingredient: Ingredient, val dried: Boolean, val grind: Int, val step: BrewStep, val honey: String
) {
    private val variety = honey.takeIf { it.isNotEmpty() }?.let(ResourceLocation::parse)

    fun matches(stack: ItemStack): Boolean =
        (!stack.`is`(Medicine.item("honey_jar")) || stack.has(RemedyComponents.honey)) &&
        (!stack.`is`(Medicine.item("spirit")) || stack.get(RemedyComponents.batch)?.quality?.let { it != Quality.RUINED } == true) &&
        (variety == null || stack.get(RemedyComponents.honey) == variety) &&
        IngredientBridge.accepts(stack) && ingredient.test(stack) && (stack.get(RemedyComponents.dried) == true) == dried &&
            (stack.get(RemedyComponents.ground)?.consistency?.ordinal ?: -1) == grind

    fun instructions(): Component {
        val line = Component.translatable("brew.rootandremedy.step", description(),
            step.temperature, step.interval / 20f, step.ticks / 20f, step.reaction, step.window / 20f)
        if (step.scorchMargin < 18) {
            line.append(Component.translatable("brew.rootandremedy.scorch", step.temperature + step.scorchMargin))
        }
        if (step.missedStirs == 1) line.append(Component.translatable("brew.rootandremedy.delicate"))
        return line
    }

    fun description(): Component {
        if (variety != null) return Component.translatableWithFallback(variety.toLanguageKey("honey"), variety.path)
        val options = ingredient.items.filter(IngredientBridge::accepts)
        val name = if (options.any { it.`is`(Medicine.item("honey_jar")) } && options.any(Medicine::isHoney)) {
            Component.translatable("brew.rootandremedy.any_honey")
        } else options.firstOrNull()?.hoverName ?: Component.translatable("brew.rootandremedy.unavailable")
        val prepared = if (dried) Component.translatable("brew.rootandremedy.dried", name) else name
        if (grind < 0) return prepared
        return Component.translatable("brew.rootandremedy.ground", Component.translatable("grind.rootandremedy.$grind"), prepared)
    }

    companion object {
        private val stepCodec = RecordCodecBuilder.create<BrewStep> { builder ->
            builder.group(
                Codec.intRange(20, 95).fieldOf("temperature").forGetter(BrewStep::temperature),
                Codec.intRange(100, 2400).fieldOf("ticks").forGetter(BrewStep::ticks),
                Codec.intRange(6, 60).fieldOf("window").forGetter(BrewStep::window),
                Codec.intRange(12, 100).fieldOf("stir_interval").forGetter(BrewStep::interval),
                Codec.intRange(-20, 20).optionalFieldOf("reaction", 0).forGetter(BrewStep::reaction),
                Codec.intRange(1, 75).optionalFieldOf("scorch_margin", 18).forGetter(BrewStep::scorchMargin),
                Codec.intRange(1, 8).optionalFieldOf("missed_stirs", 2).forGetter(BrewStep::missedStirs),
                Codec.intRange(60, 1200).optionalFieldOf("spoil_ticks", 1200).forGetter(BrewStep::spoilTicks)
            ).apply(builder, ::BrewStep)
        }
        val codec = RecordCodecBuilder.create<Addition> { builder ->
            builder.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(Addition::ingredient),
                Codec.BOOL.optionalFieldOf("dried", false).forGetter(Addition::dried),
                Codec.intRange(-1, 2).optionalFieldOf("grind", -1).forGetter(Addition::grind),
                stepCodec.fieldOf("step").forGetter(Addition::step),
                Codec.STRING.optionalFieldOf("honey", "").forGetter(Addition::honey)
            ).apply(builder, ::Addition)
        }
    }
}

data class BrewRecipe(
    val kind: String, val mastery: Int, val difficulty: Int, val additions: List<Addition>,
    val effect: ResourceLocation, val duration: Int, val amplifier: Int, val healing: Int,
    val color: Int, val yield: Int, val maxBatch: Int, val weights: List<Int>, val thresholds: List<Int>,
    val cuts: List<Int>, val charges: Int
) {
    val scoring = Scoring(weights, thresholds)
    val distillation = if (cuts.isEmpty()) null else Distillation(cuts[0], cuts[1], cuts[2])
    var revision: Int = 0
        private set

    fun bottle(id: ResourceLocation, result: Result, distilled: Boolean = false): ItemStack {
        val unfinished = distillation != null && !distilled
        val stack = ItemStack(Medicine.item(if (unfinished) "infusion" else kind))
        stack.set(RemedyComponents.batch, Batch(id, result.quality, result.accuracy, color))
        if (unfinished) {
            stack.set(RemedyComponents.infusion, revision)
            return stack
        }
        if (kind == "oil") {
            stack.set(RemedyComponents.coating, Coating(effect, duration, amplifier, result.quality.scale(charges)))
            return stack
        }
        stack.set(RemedyComponents.dose, Dose(effect, result.quality.scale(duration), amplifier,
            (healing * result.quality.instantPotency).toFloat()))
        return stack
    }

    private fun validateDose(id: ResourceLocation) {
        if (kind == "oil") {
            require(effect in WeaponOils.effects && duration > 0 && healing == 0) { "Invalid coating in $id" }
            return
        }
        val target = BuiltInRegistries.MOB_EFFECT.getHolder(effect).orElseThrow {
            IllegalArgumentException("Unknown effect $effect in $id")
        }
        when {
            kind == "antidote" -> require(!target.value().isInstantenous && healing == 0 && duration == 0) {
                "Antidote $id must remove a lasting effect without a dose"
            }
            target == MobEffects.HEAL -> require(healing > 0 && duration == 0 && amplifier == 0) {
                "Use healing alone for instant health in $id"
            }
            target.value().isInstantenous -> require(duration == 0 && healing == 0) {
                "Instant effects cannot have duration or healing in $id"
            }
            else -> require(duration > 0 && healing == 0) { "Expected a timed dose in $id" }
        }
    }

    companion object {
        private val codec = RecordCodecBuilder.create<BrewRecipe> { builder ->
            builder.group(
                Codec.STRING.fieldOf("kind").forGetter(BrewRecipe::kind),
                Codec.intRange(1, 100).fieldOf("mastery").forGetter(BrewRecipe::mastery),
                Codec.intRange(1, 100).fieldOf("difficulty").forGetter(BrewRecipe::difficulty),
                Addition.codec.listOf(1, 12).fieldOf("additions").forGetter(BrewRecipe::additions),
                ResourceLocation.CODEC.fieldOf("effect").forGetter(BrewRecipe::effect),
                Codec.intRange(0, 72000).optionalFieldOf("duration", 0).forGetter(BrewRecipe::duration),
                Codec.intRange(0, 4).optionalFieldOf("amplifier", 0).forGetter(BrewRecipe::amplifier),
                Codec.intRange(0, 20).optionalFieldOf("healing", 0).forGetter(BrewRecipe::healing),
                Codec.intRange(0, 0xffffff).fieldOf("color").forGetter(BrewRecipe::color),
                Codec.intRange(1, 4).fieldOf("yield").forGetter(BrewRecipe::yield),
                Codec.intRange(1, 4).optionalFieldOf("max_batch", 1).forGetter(BrewRecipe::maxBatch),
                Codec.INT.listOf().optionalFieldOf("weights", Scoring().weights).forGetter(BrewRecipe::weights),
                Codec.INT.listOf().optionalFieldOf("thresholds", Scoring().thresholds).forGetter(BrewRecipe::thresholds),
                Codec.INT.listOf(3, 3).optionalFieldOf("cuts", emptyList()).forGetter(BrewRecipe::cuts),
                Codec.intRange(1, 512).optionalFieldOf("charges", 8).forGetter(BrewRecipe::charges)
            ).apply(builder, ::BrewRecipe)
        }
        @Volatile var recipes: Map<ResourceLocation, BrewRecipe> = emptyMap()
            private set
    }

    open class Loader : SimpleJsonResourceReloadListener(Gson(), "rootandremedy/brew") {
        override fun apply(files: Map<ResourceLocation, JsonElement>, manager: ResourceManager, profiler: ProfilerFiller) {
            recipes = files.toSortedMap().filterValues { json ->
                val required = json.asJsonObject.get("requires_item")?.asString ?: return@filterValues true
                RootAndRemedy.mode.integrated && BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(required))
            }.mapValues { (id, json) ->
                val recipe = codec.parse(JsonOps.INSTANCE, json).getOrThrow { IllegalArgumentException("$id: $it") }
                require(recipe.kind in Medicine.medicines || recipe.kind == "oil") { "Unknown preparation type in $id" }
                require(recipe.kind != "tincture" || recipe.distillation != null) { "Missing distillation cuts in $id" }
                require(recipe.distillation == null || recipe.yield * recipe.maxBatch == 1) {
                    "Distilled preparations yield one infusion per batch in $id"
                }
                recipe.validateDose(id)
                recipe.apply { revision = json.toString().hashCode() }
            }
        }
    }
}

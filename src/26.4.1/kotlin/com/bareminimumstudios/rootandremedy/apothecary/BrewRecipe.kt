package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.CoffeeBeans
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.PreparationGate
import com.bareminimumstudios.rootandremedy.station.StationInputs
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.google.gson.JsonElement
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.FileToIdConverter
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener
import net.minecraft.util.ExtraCodecs
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient

data class Addition(
    val ingredient: Ingredient, val dried: Boolean, val grind: Int, val step: BrewStep, val honey: String,
    val tea: String = ""
) {
    internal var gate: PreparationGate? = null
    private val drink = tea.takeIf { it.isNotEmpty() }?.let(Identifier::parse)
    private val variety = honey.takeIf { it.isNotEmpty() }?.let(Identifier::parse)

    private fun allowed(stack: ItemStack) = gate?.accepts(stack) != false &&
        IngredientBridge.accepts(stack) && StationInputs.accepts(stack)

    fun matches(stack: ItemStack): Boolean =
        (!stack.`is`(Medicine.item("honey_jar")) || stack.has(RemedyComponents.honey)) &&
        (!stack.`is`(Medicine.item("spirit")) || stack.get(RemedyComponents.batch)?.let {
            it.recipe == remedyId("spirit") && it.quality != Quality.RUINED
        } == true) &&
        (drink == null || TeaBlend.cup(stack) && stack.get(RemedyComponents.batch)?.let {
            it.recipe == drink && it.quality >= Quality.STANDARD
        } == true) &&
        (variety == null || stack.get(RemedyComponents.honey) == variety) &&
        ingredient.test(stack) && allowed(stack) &&
        ((stack.get(RemedyComponents.dried) == true) == dried || IngredientBridge.rackGreen(stack)) &&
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

    private fun examples() = ingredient.items().map { ItemStack(it) }.toList().map(IngredientBridge::preparedExample)
        .filter(::allowed).sortedBy { stack ->
            CoffeeBeans.hidden(stack) || Herbs.shared.keys.any { Herbs.usePartner(it) && stack.`is`(Herbs.ingredient(it)) }
        }

    fun example() = examples().firstOrNull() ?: ItemStack.EMPTY

    fun description(): Component {
        if (drink != null) return Component.translatableWithFallback(drink.toLanguageKey("tea"), drink.path)
        if (variety != null) return Component.translatableWithFallback(variety.toLanguageKey("honey"), variety.path)
        val options = examples()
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
                Ingredient.CODEC.fieldOf("ingredient").forGetter(Addition::ingredient),
                Codec.BOOL.optionalFieldOf("dried", false).forGetter(Addition::dried),
                Codec.intRange(-1, 2).optionalFieldOf("grind", -1).forGetter(Addition::grind),
                stepCodec.fieldOf("step").forGetter(Addition::step),
                Codec.STRING.optionalFieldOf("honey", "").forGetter(Addition::honey),
                Codec.STRING.optionalFieldOf("tea", "").forGetter(Addition::tea)
            ).apply(builder, ::Addition)
        }
    }
}

data class BrewRecipe(
    val kind: String, val mastery: Int, val difficulty: Int, val additions: List<Addition>,
    val effect: Identifier, val duration: Int, val amplifier: Int, val healing: Int,
    val color: Int, val yield: Int, val maxBatch: Int, val weights: List<Int>, val thresholds: List<Int>,
    val cuts: List<Int>, val charges: Int, val secondary: String = ""
) {
    val scoring = Scoring(weights, thresholds)

    fun mixing(level: Int): Mixing? {
        val config = RootAndRemedy.config
        if (!config.naturalMixing.get()) return null
        val skims = when {
            difficulty < config.skimDifficulty.get() -> 0
            difficulty >= config.advancedDifficulty.get() -> config.advancedSkimLaps.get()
            else -> config.regularSkimLaps.get()
        }
        val experience = ((level - mastery).coerceAtLeast(0) / 8).coerceAtMost(config.masteryGrace.get())
        return Mixing.recipe(kind, difficulty, additions.maxOf { it.step.temperature },
            additions.maxOf { it.grind }.coerceAtLeast(0), skims,
            config.mixingGrace.get() + experience, config.recoveryPerLap.get()).copy(
            pulseThreshold = config.volatilityThreshold.get(), foldThreshold = config.viscosityThreshold.get(),
            pulsePause = config.volatilePause.get(), foldPause = config.heavyPause.get(),
            dissolveGrace = config.dissolveGrace.get(), heatGrace = config.stableHeatGrace.get()
        )
    }
    val distillation = if (cuts.isEmpty()) null else Distillation(cuts[0], cuts[1], cuts[2])
    var revision: Int = 0
        private set

    fun bottle(id: Identifier, result: Result, distilled: Boolean = false): ItemStack {
        if (kind == "beeswax" || kind == "pressed_oil") return ItemStack(Medicine.item(kind))
        val unfinished = distillation != null && !distilled
        val stack = ItemStack(Medicine.item(if (unfinished) "infusion" else kind))
        stack.set(RemedyComponents.batch, Batch(id, result.quality, result.accuracy, color))
        if (unfinished) {
            stack.set(RemedyComponents.infusion, revision)
            return stack
        }
        val config = RootAndRemedy.config
        if (kind == "oil") {
            val uses = (result.quality.scale(charges) * config.oilCharges.get() / 100).coerceIn(1, 4096)
            val ticks = (duration * config.oilDuration.get() / 100).coerceIn(1, 72000)
            stack.set(RemedyComponents.coating, Coating(effect, ticks, WeaponOils.potency(effect.path, result.quality, amplifier), uses))
            return stack
        }
        if (kind == "medicinal_tea" && result.quality < Quality.REFINED) return stack
        if (secondary.isNotEmpty()) stack.set(RemedyComponents.secondary, Identifier.parse(secondary))
        val scaled = config.qualityMedicine.get()
        val strength = when {
            !scaled || kind == "antidote" || healing > 0 -> amplifier
            effect.namespace == "minecraft" && effect.path in singleLevel -> 0
            else -> result.quality.amplifier(config.medicineStrength.get()[id.path] ?: (amplifier + 2))
        }
        val healed = if (scaled) healing * result.quality.instantPotency else healing.toDouble()
        stack.set(RemedyComponents.dose, Dose(effect, result.quality.scale(duration), strength, healed.toFloat()))
        return stack
    }

    private fun validateDose(id: Identifier) {
        if (kind == "beeswax" || kind == "pressed_oil") {
            require(distillation == null && yield * maxBatch <= 16)
            return
        }
        if (kind == "oil") {
            require(effect in WeaponOils.effects && duration > 0 && healing == 0) { "Invalid coating in $id" }
            return
        }
        if (kind == "medicinal_tea") {
            require(mastery >= 40 && difficulty >= 60 && additions.size >= 4 && additions.first().tea.isNotEmpty() &&
                additions.any { it.grind >= 0 } && additions.any { it.honey.isNotEmpty() } &&
                additions.all { it.step.window <= 12 } && scoring.thresholds[3] >= 80 && duration > 0 && yield * maxBatch == 1) {
                "Medicinal tea $id needs an advanced, single-serving recipe with brewed tea, ground herbs and specific honey"
            }
        }
        if (secondary.isNotEmpty()) {
            val second = Identifier.parse(secondary)
            require(kind == "tincture" && mastery >= 75 && duration in 1..1200 && second != effect &&
                BuiltInRegistries.MOB_EFFECT.get(second).orElse(null)?.value()?.isInstantaneous == false) {
                "Invalid secondary effect for compound $id"
            }
        }
        val target = BuiltInRegistries.MOB_EFFECT.get(effect).orElseThrow {
            IllegalArgumentException("Unknown effect $effect in $id")
        }
        when {
            kind == "antidote" -> require(!target.value().isInstantaneous && healing == 0 && duration == 0) {
                "Antidote $id must remove a lasting effect without a dose"
            }
            target == MobEffects.INSTANT_HEALTH -> require(healing > 0 && duration == 0 && amplifier == 0) {
                "Use healing alone for instant health in $id"
            }
            target.value().isInstantaneous -> require(duration == 0 && healing == 0) {
                "Instant effects cannot have duration or healing in $id"
            }
            else -> require(duration > 0 && healing == 0) { "Expected a timed dose in $id" }
        }
    }

    companion object {
        private val singleLevel = setOf("night_vision", "invisibility", "fire_resistance", "water_breathing",
            "slow_falling", "dolphins_grace")

        private val codec = RecordCodecBuilder.create<BrewRecipe> { builder ->
            builder.group(
                Codec.STRING.fieldOf("kind").forGetter(BrewRecipe::kind),
                Codec.intRange(1, 100).fieldOf("mastery").forGetter(BrewRecipe::mastery),
                Codec.intRange(1, 100).fieldOf("difficulty").forGetter(BrewRecipe::difficulty),
                Addition.codec.listOf(1, 12).fieldOf("additions").forGetter(BrewRecipe::additions),
                Identifier.CODEC.fieldOf("effect").forGetter(BrewRecipe::effect),
                Codec.intRange(0, 72000).optionalFieldOf("duration", 0).forGetter(BrewRecipe::duration),
                Codec.intRange(0, 4).optionalFieldOf("amplifier", 0).forGetter(BrewRecipe::amplifier),
                Codec.intRange(0, 20).optionalFieldOf("healing", 0).forGetter(BrewRecipe::healing),
                Codec.intRange(0, 0xffffff).fieldOf("color").forGetter(BrewRecipe::color),
                Codec.intRange(1, 4).fieldOf("yield").forGetter(BrewRecipe::yield),
                Codec.intRange(1, 4).optionalFieldOf("max_batch", 1).forGetter(BrewRecipe::maxBatch),
                Codec.INT.listOf().optionalFieldOf("weights", Scoring().weights).forGetter(BrewRecipe::weights),
                Codec.INT.listOf().optionalFieldOf("thresholds", Scoring().thresholds).forGetter(BrewRecipe::thresholds),
                Codec.INT.listOf(3, 3).optionalFieldOf("cuts", emptyList()).forGetter(BrewRecipe::cuts),
                Codec.intRange(1, 512).optionalFieldOf("charges", 8).forGetter(BrewRecipe::charges),
                Codec.STRING.optionalFieldOf("secondary", "").forGetter(BrewRecipe::secondary)
            ).apply(builder, ::BrewRecipe)
        }
        @Volatile var recipes: Map<Identifier, BrewRecipe> = emptyMap()
            private set
    }

    open class Loader : SimpleJsonResourceReloadListener<JsonElement>(ExtraCodecs.JSON, FileToIdConverter.json("rootandremedy/brew")) {
        override fun apply(files: Map<Identifier, JsonElement>, manager: ResourceManager, profiler: ProfilerFiller) {
            recipes = files.toSortedMap().filterValues { json ->
                val required = json.asJsonObject.get("requires_item")?.asString ?: return@filterValues true
                RootAndRemedy.mode.integrated && BuiltInRegistries.ITEM.containsKey(Identifier.parse(required))
            }.mapValues { (id, json) ->
                val recipe = codec.parse(RootAndRemedy.recipeOps, json).getOrThrow { IllegalArgumentException("$id: $it") }
                require(recipe.kind in Medicine.medicines || recipe.kind in listOf("oil", "pressed_oil", "beeswax")) { "Unknown preparation type in $id" }
                require(recipe.kind != "tincture" || recipe.distillation != null) { "Missing distillation cuts in $id" }
                require(recipe.distillation == null || recipe.yield * recipe.maxBatch == 1) {
                    "Distilled preparations yield one infusion per batch in $id"
                }
                val additions = json.asJsonObject.getAsJsonArray("additions")
                recipe.additions.forEachIndexed { index, addition ->
                    addition.gate = PreparationGate.forIngredient(additions[index].asJsonObject.get("ingredient"))
                }
                recipe.validateDose(id)
                recipe.apply { revision = json.toString().hashCode() }
            }.filterValues { it.kind != "oil" || WeaponOils.enabled(it.effect) }
        }
    }
}

package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.minecraft.resources.FileToIdConverter
import net.minecraft.util.ExtraCodecs
import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.apothecary.Coffee
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.Steeping
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.remedyId
import com.google.gson.JsonElement
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.crafting.Ingredient

/** Kettle recipes deliberately have no effect, potency or XP fields. */
data class TeaBlend(
    val base: Ingredient, val dried: Boolean, val grind: Int, val color: Int, val heat: Int, val ticks: Int
) {
    val steep = Steeping(heat, ticks)

    private var gate: PreparationGate? = null
    private fun allowed(stack: ItemStack) = gate?.accepts(stack) != false && IngredientBridge.accepts(stack)

    fun accepts(stack: ItemStack) = base.test(stack) && allowed(stack) &&
        (!dried || stack.get(RemedyComponents.dried) == true) &&
        (stack.get(RemedyComponents.ground)?.consistency?.ordinal ?: -1) == grind

    fun example(): ItemStack? = base.items().map { ItemStack(it) }.toList().map(IngredientBridge::preparedExample).firstOrNull { item ->
        !item.isEmpty && !item.`is`(Items.BARRIER) && allowed(item) &&
            Herbs.shared.keys.none { name -> Herbs.usePartner(name) && item.`is`(Herbs.ingredient(name)) }
    }

    fun guide(id: Identifier): Component? = example()?.let { guide(id, it) }

    fun guide(id: Identifier, stack: ItemStack): Component {
        val prepared = if (dried) Component.translatable("brew.rootandremedy.dried", stack.hoverName) else stack.hoverName
        val ingredient = if (grind >= 0) Component.translatable("brew.rootandremedy.ground",
            Component.translatable("grind.rootandremedy.$grind"), prepared) else prepared
        return Component.translatable("guide.rootandremedy.tea",
            Component.translatableWithFallback(id.toLanguageKey("tea"), id.path), ingredient, heat, ticks / 20f)
    }

    companion object {
        val kettles = listOf("copper_kettle", "iron_kettle")
        val cups = listOf("teacup", "mug", "tea_glass")
        val drinkware = cups + "jug"
        val vessels = drinkware + "teapot"
        private val pitchers = setOf(remedyId("hibiscus"), remedyId("rooibos"), remedyId("berry_blend"))
        fun pitcher(id: Identifier?) = id in pitchers
        fun glass(stack: ItemStack) = stack.`is`(Medicine.item("tea_glass"))
        fun teapot(stack: ItemStack) = stack.`is`(Medicine.item("teapot"))
        fun jug(stack: ItemStack) = stack.`is`(Medicine.item("jug"))
        val ingredients = listOf("oolong_leaves", "black_tea_leaves", "coffee_cherry", "light_roast",
            "roasted_coffee", "dark_roast", "burnt_coffee", "golden_coffee_beans",
            "crushed_sunflower", "crushed_seeds", "pressed_oil", "beeswax")
        fun cup(stack: ItemStack) = cups.any { stack.`is`(Medicine.item(it)) }
        fun emptyCup(stack: ItemStack) = cup(stack) && !stack.has(RemedyComponents.batch)
        fun coffee(id: Identifier?) = if (id?.namespace == MOD_ID) Coffee.of(id.path) else null
        fun isCoffee(id: Identifier?) = coffee(id) != null

        private val codec = RecordCodecBuilder.create<TeaBlend> { builder ->
            builder.group(
                Ingredient.CODEC.fieldOf("base").forGetter(TeaBlend::base),
                Codec.BOOL.optionalFieldOf("dried", false).forGetter(TeaBlend::dried),
                Codec.intRange(-1, 2).optionalFieldOf("grind", -1).forGetter(TeaBlend::grind),
                Codec.intRange(0, 0xffffff).fieldOf("color").forGetter(TeaBlend::color),
                Codec.intRange(60, 95).fieldOf("heat").forGetter(TeaBlend::heat),
                Codec.intRange(40, 600).fieldOf("ticks").forGetter(TeaBlend::ticks)
            ).apply(builder, ::TeaBlend)
        }
        @Volatile var recipes: Map<Identifier, TeaBlend> = emptyMap()
            private set
    }

    open class Loader : SimpleJsonResourceReloadListener<JsonElement>(ExtraCodecs.JSON, FileToIdConverter.json("rootandremedy/tea")) {
        override fun apply(files: Map<Identifier, JsonElement>, manager: ResourceManager, profiler: ProfilerFiller) {
            recipes = files.toSortedMap().mapValues { (id, json) ->
                codec.parse(RootAndRemedy.recipeOps, json).getOrThrow { IllegalArgumentException("$id: $it") }.apply {
                    gate = PreparationGate.forIngredient(json.asJsonObject.get("base"))
                }
            }
        }
    }
}

package com.bareminimumstudios.rootandremedy.compat.viewer

import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.item.alchemy.PotionContents
import com.bareminimumstudios.rootandremedy.station.Reagent
import com.bareminimumstudios.rootandremedy.apothecary.KettleIngredients
import com.bareminimumstudios.rootandremedy.station.KettleInfusions
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.IngredientSupply
import com.bareminimumstudios.rootandremedy.apothecary.Mastery
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.TeaKettle
import net.minecraft.server.level.ServerPlayer
import com.bareminimumstudios.rootandremedy.apothecary.Batch
import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.RemedyDescription
import com.bareminimumstudios.rootandremedy.apothecary.WeaponOils
import com.bareminimumstudios.rootandremedy.apothecary.Result
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.IngredientProperties
import com.bareminimumstudios.rootandremedy.station.HoneyVariety
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import net.minecraft.core.RegistryAccess
import net.minecraft.core.registries.Registries
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.core.component.DataComponents
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.Identifier
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.DyedItemColor

data class GuidePage(val id: Identifier, val stack: ItemStack, val lines: List<Component>, val mastery: Int = 1, val inputs: List<ItemStack> = emptyList())

/** One-way display data. Clients never submit a recipe, quality score or output. */
class GuidePayload(val first: Boolean, val pages: List<GuidePage>, val level: Int = 0,
    val supplies: Map<Identifier, Int> = emptyMap()) : CustomPacketPayload {
    override fun type() = TYPE

    private fun write(buffer: RegistryFriendlyByteBuf) {
        buffer.writeBoolean(first)
        buffer.writeVarInt(level)
        buffer.writeVarInt(supplies.size)
        supplies.forEach { (id, mask) -> buffer.writeIdentifier(id); buffer.writeVarInt(mask) }
        buffer.writeVarInt(pages.size)
        pages.forEach { page ->
            buffer.writeIdentifier(page.id)
            buffer.writeVarInt(page.mastery)
            ItemStack.STREAM_CODEC.encode(buffer, page.stack)
            buffer.writeVarInt(page.inputs.size)
            page.inputs.forEach { input -> ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, input) }
            buffer.writeVarInt(page.lines.size)
            page.lines.forEach { line -> ComponentSerialization.STREAM_CODEC.encode(buffer, line) }
        }
    }

    fun receive() {
        if (first || level > 0) {
            mastery = level.coerceAtLeast(1)
            available = supplies
        }
        if (pages.isEmpty() && !first) return
        clientPages = if (first) pages else clientPages + pages
    }

    companion object {
        @Volatile var available = emptyMap<Identifier, Int>()
            private set

        fun status(player: ServerPlayer, station: StationInventory, level: Int): GuidePayload {
            val config = RootAndRemedy.config
            if (!config.bookAvailability.get() || station !is BrewingCauldron && station !is TeaKettle)
                return GuidePayload(false, emptyList(), level)
            val items = player.inventory.nonEquipmentItems.filterNot { it.isEmpty }
            val masks = mutableMapOf<Identifier, Int>()
            if (station is BrewingCauldron && station.bottles == 0) {
                val batch = station.fill
                val counts = IntArray(items.size) { items[it].count }
                for ((id, recipe) in BrewRecipe.recipes) {
                    if (recipe.mastery > level || masks.size >= 1024) continue
                    val key = remedyId("brew/${id.namespace}/${id.path}")
                    if (batch > minOf(recipe.maxBatch, Mastery.maxBatch(level, config.batchInterval.get()))) {
                        masks[key] = -1
                        continue
                    }
                    val done = if (station.guideRecipe == id) station.guideStage.coerceAtMost(recipe.additions.size) else 0
                    val mask = IngredientSupply.mask(counts, batch, recipe.additions.size - done) { step, slot ->
                        recipe.additions[step + done].matches(items[slot])
                    }
                    masks[key] = (mask shl done) or ((1 shl done) - 1)
                }
            }
            if (station is TeaKettle && station.roast == null && !station.finished) {
                val amount = station.servings.coerceAtLeast(1)
                for ((id, recipe) in TeaBlend.recipes) {
                    if (masks.size >= 1024) break
                    val started = station.blend == id
                    val needed = amount - if (started) station.basePortions else 0
                    // Only one item type can fill a partially loaded kettle, even for a broad tag.
                    val enough = needed <= 0 || items.withIndex().any { (index, item) ->
                        if (started && item.item != station[0].item || item.has(RemedyComponents.batch) ||
                            !recipe.accepts(item)) return@any false
                        var quantity = item.count
                        for (other in index+1 until items.size) {
                            if (quantity >= needed) break
                            val next = items[other]
                            if (next.item == item.item && !next.has(RemedyComponents.batch) && recipe.accepts(next))
                                quantity += next.count
                        }
                        quantity >= needed
                    }
                    val baseMask = if (enough && (station.blend == null || started)) 1 else 0
                    masks[remedyId("tea/${id.namespace}/${id.path}")] = baseMask
                    val tea = KettleInfusions.base(id) ?: continue
                    if (masks.size >= 1024) break
                    fun supplied(column: Int, accepts: (ItemStack) -> Boolean): Boolean {
                        val loaded = (0 until amount).map { station[it * KettleIngredients.COLUMNS + column] }.filterNot { it.isEmpty }
                        if (loaded.any { !accepts(it) }) return false
                        if (loaded.size == amount) return true
                        return items.filter { accepts(it) && (loaded.isEmpty() || it.item == loaded.first().item) }
                            .groupBy { it.item }.values.any { stacks -> stacks.sumOf { it.count } >= amount - loaded.size }
                    }
                    val herb = supplied(1) { KettleInfusions.accepts(tea, it) }
                    val honey = supplied(2) { Medicine.isHoney(it) }
                    masks[remedyId("tea/${id.namespace}/${id.path}/${tea.id}")] =
                        baseMask + (if (herb) 2 else 0) + (if (honey) 4 else 0)
                }
            }
            return GuidePayload(false, emptyList(), level, masks)
        }

        val TYPE = CustomPacketPayload.Type<GuidePayload>(remedyId("guide"))
        val CODEC: StreamCodec<RegistryFriendlyByteBuf, GuidePayload> = CustomPacketPayload.codec(
            GuidePayload::write, ::read
        )
        @Volatile private var clientPages = emptyList<GuidePage>()
        @Volatile var mastery = 1
            private set
        val pages get() = clientPages

        private fun read(buffer: RegistryFriendlyByteBuf): GuidePayload {
            val first = buffer.readBoolean()
            val level = buffer.readVarInt()
            val masks = mutableMapOf<Identifier, Int>()
            repeat(buffer.readVarInt().also { require(it in 0..1024) }) { masks[buffer.readIdentifier()] = buffer.readVarInt() }
            val pages = List(buffer.readVarInt().also { require(it in 0..16) }) {
                val id = buffer.readIdentifier()
                val required = buffer.readVarInt()
                val stack = ItemStack.STREAM_CODEC.decode(buffer)
                val inputs = List(buffer.readVarInt().also { require(it in 0..16) }) {
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer)
                }
                val lines = List(buffer.readVarInt().also { require(it in 0..16) }) {
                    ComponentSerialization.STREAM_CODEC.decode(buffer)
                }
                GuidePage(id, stack, lines, required, inputs)
            }
            return GuidePayload(first, pages, level, masks)
        }

        fun subtype(stack: ItemStack): String =
            (stack.get(RemedyComponents.batch)?.recipe ?: stack.get(RemedyComponents.honey))?.toString().orEmpty()

        fun extra(stack: ItemStack) = stack.item is Medicine || (TeaBlend.cup(stack) || TeaBlend.jug(stack)) && subtype(stack).isNotEmpty()

        fun populate(output: CreativeModeTab.Output) {
            for (item in BuiltInRegistries.ITEM) {
                val id = BuiltInRegistries.ITEM.getKey(item)
                if (id.namespace == "rootandremedy" && item !is Medicine) output.accept(item)
            }
            for (page in pages) {
                if (page.id.path.startsWith("station/") || page.id.path.startsWith("ingredient/")) continue
                if (subtype(page.stack).isNotEmpty()) output.accept(page.stack.copyWithCount(1))
            }
        }

        fun create(access: RegistryAccess? = null): List<GuidePayload> {
            val pages = mutableListOf<GuidePage>()
            for (name in listOf("crushed_seeds", "crushed_sunflower")) {
                pages.add(GuidePage(remedyId("ingredient/$name"), ItemStack(Medicine.item(name)),
                    listOf(Component.translatable("guide.rootandremedy.$name"))))
            }
            for (name in PreparationStations.blocks.keys) {
                val item = ItemStack(PreparationStations.block(name))
                pages.add(GuidePage(remedyId("station/$name"), item, listOf(Component.translatable("guide.rootandremedy.$name"))))
            }
            for ((stack, rule) in IngredientProperties.examples()) {
                val key = BuiltInRegistries.ITEM.getKey(stack.item)
                val suffix = "${key.namespace}/${key.path}"
                if (rule.dryTicks > 0 && IngredientBridge.canDry(stack)) {
                    val result = IngredientBridge.dry(stack.copyWithCount(1))
                    pages.add(GuidePage(remedyId("dry/$suffix"), result,
                        listOf(Component.translatable("book.rootandremedy.dry", stack.hoverName, (rule.dryTicks + 19) / 20)),
                        inputs = listOf(stack)))
                }
                if (rule.strokes > 0 && key.toString() !in setOf("minecraft:pumpkin_seeds", "minecraft:sunflower")) {
                    pages.add(GuidePage(remedyId("grind/$suffix"), stack,
                        listOf(Component.translatable("book.rootandremedy.grind", rule.strokes))))
                }
            }
            for (reagent in Reagent.entries.filter { it.enabled }) {
                val ingredient = access?.lookupOrThrow(Registries.ITEM)?.get(reagent.input)?.orElse(null)
                    ?.firstOrNull()?.value() ?: continue
                pages.add(GuidePage(remedyId("distill/${reagent.id}"), ItemStack(Medicine.item(reagent.id)),
                    listOf(Component.translatable("guide.rootandremedy.reagent", ItemStack(ingredient).hoverName,
                        RootAndRemedy.config.reagentMastery.get()), Component.translatable("guide.rootandremedy.reagent_collect")),
                    RootAndRemedy.config.reagentMastery.get(), listOf(ItemStack(ingredient), ItemStack(Items.POTION).apply {
                        set(DataComponents.POTION_CONTENTS, PotionContents(Potions.WATER))
                    })))
            }
            val cuts = Alembic.spiritCuts
            pages.add(GuidePage(remedyId("distill/spirit"), ItemStack(Medicine.item("spirit")),
                listOf(Component.translatable("book.rootandremedy.spirit"),
                    Component.translatable("guide.rootandremedy.cuts", cuts.start / 20f, cuts.end / 20f, (cuts.window + RootAndRemedy.config.cutGrace.get()).coerceAtMost(30) / 20f)), RootAndRemedy.config.spiritMastery.get()))
            for ((id, honey) in HoneyVariety.varieties) {
                val item = ItemStack(Medicine.item("honey_jar"))
                item.set(RemedyComponents.honey, id)
                item.set(DataComponents.DYED_COLOR, DyedItemColor(honey.color))
                val notes = mutableListOf<Component>()
                val plants = honey.flowerTag?.let { tag ->
                    access?.lookupOrThrow(Registries.BLOCK)?.get(tag)?.orElse(null)
                        ?.map { it.value() }?.distinctBy { it.descriptionId }
                }.orEmpty()
                val places = honey.biomeTag?.let { tag ->
                    access?.lookupOrThrow(Registries.BIOME)?.get(tag)?.orElse(null)
                        ?.map { it.unwrapKey().get().identifier() }
                }.orEmpty()
                fun names(options: List<Component>): Component {
                    val list = Component.empty()
                    for ((index, option) in options.withIndex()) {
                        if (index != 0) list.append(", ")
                        list.append(option)
                    }
                    return list
                }
                if (honey.flowerTag != null) {
                    notes.add(if (plants.isEmpty()) Component.translatable("book.rootandremedy.no_flowers")
                        else Component.translatable("book.rootandremedy.flowers", names(plants.map { it.name }), honey.dominance))
                }
                if (honey.biomeTag != null) {
                    notes.add(if (places.isEmpty()) Component.translatable("book.rootandremedy.no_biome")
                        else Component.translatable("book.rootandremedy.biome", names(places.map {
                            Component.translatableWithFallback(it.toLanguageKey("biome"), it.path.substringAfterLast('/').replace('_', ' '))
                        })))
                }
                if (notes.isEmpty()) notes.add(Component.translatable("book.rootandremedy.wild"))
                notes.add(Component.translatable("guide.rootandremedy.honey", honey.ticks / 1200))
                pages.add(GuidePage(remedyId("honey/${id.namespace}/${id.path}"), item, notes,
                    inputs = plants.map { ItemStack(it) }.filterNot { it.isEmpty }.take(4)))
            }
            for ((id, blend) in TeaBlend.recipes) {
                val sample = blend.example() ?: continue
                val line = blend.guide(id, sample)
                val pitcher = TeaBlend.pitcher(id)
                val item = ItemStack(PreparationStations.block(if (pitcher) "jug" else "teacup"))
                if (pitcher) item.set(RemedyComponents.servings, 3)
                item.set(RemedyComponents.batch, Batch(id, Quality.STANDARD, 100, blend.color))
                pages.add(GuidePage(remedyId("tea/${id.namespace}/${id.path}"), item,
                    listOf(Component.translatable(if (pitcher) "book.rootandremedy.glass" else "book.rootandremedy.cup"), line,
                        Component.translatable(if (TeaBlend.isCoffee(id)) "effect.rootandremedy.caffeinated.description" else "book.rootandremedy.plain")) +
                        (if (TeaBlend.isCoffee(id)) listOf(Component.translatable("book.rootandremedy.milk")) else emptyList()),
                    inputs = listOf(sample)))
                KettleInfusions.base(id)?.let { tea ->
                    val herb = ItemStack(Medicine.item(tea.herb))
                    herb.set(RemedyComponents.dried, true)
                    val cup = item.copy()
                    cup.set(RemedyComponents.batch, Batch(remedyId(tea.id), Quality.REFINED, 100, blend.color))
                    pages.add(GuidePage(remedyId("tea/${id.namespace}/${id.path}/${tea.id}"), cup,
                        listOf(KettleInfusions.guide(tea), Component.translatable("book.rootandremedy.cup"), line), KettleInfusions.level(tea),
                        listOf(sample, herb, ItemStack(Items.HONEY_BOTTLE))))
                }
                if (pitcher) {
                    val glass = ItemStack(PreparationStations.block("tea_glass"))
                    glass.set(RemedyComponents.batch, Batch(id, Quality.STANDARD, 100, blend.color))
                    pages.add(GuidePage(remedyId("glass/${id.namespace}/${id.path}"), glass,
                        listOf(line, Component.translatable("guide.rootandremedy.tea_glass"))))
                }
            }
            for ((id, recipe) in BrewRecipe.recipes) {
                val grade = if (recipe.kind == "medicinal_tea") Quality.REFINED else Quality.STANDARD
                val item = recipe.bottle(id, Result(recipe.thresholds[grade.ordinal - 1], grade), true)
                val lines = mutableListOf<Component>()
                lines.add(Component.translatable("brew.rootandremedy.guide", Medicine.name(id),
                    recipe.mastery, recipe.yield, recipe.maxBatch))
                if (grade == Quality.REFINED) lines.add(Component.translatable("guide.rootandremedy.refined"))
                lines.add(Component.translatable(when {
                    recipe.kind == "beeswax" -> "work.rootandremedy.wax"
                    recipe.distillation != null -> "book.rootandremedy.infusion"
                    else -> "book.rootandremedy.bottles"
                }, recipe.yield))
                item.get(RemedyComponents.coating)?.let { oil ->
                    WeaponOils.describe(oil)?.let { lines.add(it) }
                    lines.add(Component.translatable("oil.rootandremedy." + WeaponOils.hint(oil)))
                }
                if (recipe.kind == "pressed_oil") lines.add(Component.translatable("work.rootandremedy.press"))
                recipe.mixing(recipe.mastery)?.let { profile ->
                    val tier = when {
                        profile.potency >= 80 -> "master"
                        profile.potency >= 60 -> "expert"
                        profile.potency >= 35 -> "skilled"
                        profile.potency >= 20 -> "apprentice"
                        else -> "everyday"
                    }
                    if (lines.size + recipe.additions.size + (if (recipe.distillation == null) 0 else 1) < 16) {
                        val hint = Component.translatable("mix.rootandremedy.$tier")
                            .append(" - ").append(Component.translatable("mix.rootandremedy.${profile.style}"))
                        hint.append(Component.translatable(if (profile.skimEvery == 0) "mix.rootandremedy.no_skim"
                            else "mix.rootandremedy.skim", profile.skimEvery))
                        lines.add(hint)
                    }
                }
                recipe.additions.mapTo(lines) { it.instructions() }
                recipe.distillation?.let {
                    lines.add(Component.translatable("guide.rootandremedy.cuts", it.start / 20f, it.end / 20f, (it.window + RootAndRemedy.config.cutGrace.get()).coerceAtMost(30) / 20f))
                }
                if (RootAndRemedy.config.recipePreviews.get() && lines.size <= 14) {
                    RemedyDescription.preview(item)?.let(lines::add)
                    val best = recipe.bottle(id, Result(100, Quality.MASTERWORK), true)
                    RemedyDescription.preview(best)?.let(lines::add)
                }
                pages.add(GuidePage(remedyId("brew/${id.namespace}/${id.path}"), item, lines, recipe.mastery,
                    recipe.additions.map { it.example() }))
            }
            return pages.chunked(16).mapIndexed { index, chunk -> GuidePayload(index == 0, chunk) }
        }
    }
}

package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Caffeinated
import com.bareminimumstudios.rootandremedy.apothecary.Infusion
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.OilRules
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.RemedyDescription
import com.bareminimumstudios.rootandremedy.apothecary.WeaponOils
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.compat.TeaLeaf
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.KettleInfusions
import com.bareminimumstudios.rootandremedy.station.StationInputs
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.bareminimumstudios.rootandremedy.station.readPailWear
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.Minecraft
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.world.item.ItemStack

object ApothecaryTips {
    private const val SAGE = 0xA6BEA1
    private const val CREAM = 0xF2E4BE
    private const val GREEN = 0x97DC98
    private const val AQUA = 0x89DCE0
    private const val GOLD = 0xF2C875
    private const val LAVENDER = 0xD1B1EE
    private const val RED = 0xFF927F
    private val grades = intArrayOf(RED, 0xE59A6A, 0xC6A18A, CREAM, GREEN, AQUA, GOLD)

    private fun word(key: String, color: Int, vararg args: Any) =
        Component.translatable(key, *args).withColor(color)

    fun append(stack: ItemStack, lines: MutableList<Component>) {
        if (stack.isEmpty) return
        val config = RootAndRemedy.config
        val details = config.expandedTooltips.get() || InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT)
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        val own = id.namespace == MOD_ID
        val batch = stack.get(RemedyComponents.batch)
        val oil = stack.get(RemedyComponents.coating)
        val medicine = stack.item as? Medicine
        val dried = stack.get(RemedyComponents.dried) == true
        val grind = stack.get(RemedyComponents.ground)
        val herb = own && (id.path in Herbs.species || id.path == "tea_cutting")
        val placement = if (own && config.placementTips.get()) when (id.path) {
            "brewing_cauldron" -> "cauldron"
            "iron_kettle", "copper_kettle" -> "kettle"
            "wooden_hive", "birch_hive", "mushroom_log_hive" -> "hive"
            "alembic" -> "alembic"
            "mortar_and_pestle" -> "mortar"
            else -> null
        } else null
        if (placement == null && medicine == null && batch == null && oil == null && !dried && grind == null && !herb) {
            if (config.containerHints.get() && StationInputs.container(stack)) {
                val key = when {
                    StationInputs.waterReturn(stack) != null -> "water"
                    StationInputs.milkReturn(stack) != null -> "milk"
                    StationInputs.honeyReturn(stack) != null -> "honey"
                    else -> return
                }
                lines.add(word("note.rootandremedy.container.$key", AQUA))
                if (details && id.namespace == "temperandtang" && id.path in listOf("water_pail", "milk_pail")) {
                    lines.add(word("note.rootandremedy.container.pail", GOLD, 5 - readPailWear(stack).coerceIn(0, 5)))
                }
                return
            }
            PreparationRendering.basicHints(stack, lines)
            return
        }

        val rows = mutableListOf<Component>()
        var more = false
        fun extra(block: () -> Unit) {
            more = true
            if (details) block()
        }
        if (placement != null) {
            rows.add(word("note.rootandremedy.place.$placement", CREAM))
            if (placement == "hive") {
                rows.add(word(if (config.requireOpenSky.get()) "note.rootandremedy.outdoors" else "note.rootandremedy.flight", GOLD))
                extra {
                    rows.add(word("note.rootandremedy.flowers", AQUA, config.minimumFlowers.get(), config.hiveRadius.get()))
                    if (config.naturalColonization.get()) rows.add(word("note.rootandremedy.colony", GREEN))
                }
            } else extra { rows.add(word("guide.rootandremedy.${id.path}", SAGE)) }
        }
        if (batch != null && medicine != null) {
            RemedyDescription.benefit(stack)?.let { rows.add(it.withColor(GREEN)) }
            if (medicine.kind == "infusion") rows.add(word("tooltip.rootandremedy.distill", GOLD))
            if (medicine.kind == "medicinal_tea" && !stack.has(RemedyComponents.dose))
                rows.add(word("tea.rootandremedy.plain", SAGE))
            stack.get(RemedyComponents.secondary)?.let { second ->
                val dose = stack.get(RemedyComponents.dose) ?: return@let
                rows.add(word("tooltip.rootandremedy.duration", AQUA,
                    Component.translatable(second.toLanguageKey("effect")), 1, (dose.duration / 2).coerceAtLeast(1) / 20f))
            }
        }
        if (oil != null) {
            val effect = if (medicine != null) Component.empty() else Component.translatable(oil.effect.toLanguageKey("effect"))
            if (oil.effect.path in OilRules.strengths)
                effect.append(Component.translatable(if (medicine != null) "tip.rootandremedy.level" else "tooltip.rootandremedy.oil_level", WeaponOils.strength(oil)))
            val active = WeaponOils.enabled(oil.effect)
            rows.add(word("tooltip.rootandremedy.coating", AQUA, effect.withColor(CREAM), oil.charges))
            if (!active) rows.add(word("oil.rootandremedy.disabled", RED))
            else {
                WeaponOils.describe(oil)?.let { rows.add(0, it.copy().withColor(GREEN)) }
                if (medicine != null) rows.add(word("oil.rootandremedy." + WeaponOils.hint(oil), GOLD))
            }
            if (active) extra {
                if (medicine != null) {
                    val percent = WeaponOils.arrows(oil)
                    if (percent > 0) {
                        rows.add(word("tip.rootandremedy.arrows", AQUA, oil.charges))
                        rows.add(word("note.rootandremedy.keep", SAGE))
                    }
                    if (percent > 0 && oil.effect.path !in OilRules.arrowOnly)
                        rows.add(word("tip.rootandremedy.arrow_time", AQUA, OilRules.duration(oil.duration, percent) / 20f))
                }
                for (name in WeaponOils.exclusions(oil)) rows.add(word("tip.rootandremedy.excludes", 0xFFB26F, name))
            }
        }
        if (batch != null && medicine != null) {
            val rank = batch.quality.ordinal
            rows.add(word("tooltip.rootandremedy.quality", SAGE,
                word("quality.rootandremedy.$rank", grades[rank]), Component.literal(batch.accuracy.toString()).withColor(AQUA)))
            if (stack.has(RemedyComponents.dose) && config.cooldownTicks() > 0)
                rows.add(word("tip.rootandremedy.cooldown", AQUA, (config.cooldownTicks() / 20.0).toString().removeSuffix(".0")))
        }
        if (medicine != null) extra {
            if (batch != null && config.recipePreviews.get()) {
                val key = "brew/${batch.recipe.namespace}/${batch.recipe.path}"
                GuidePayload.pages.firstOrNull { it.id.path == key }?.let { page ->
                    rows.add(word("tip.rootandremedy.recipe", LAVENDER, page.mastery))
                    page.lines.mapNotNull { line ->
                        val step = line.contents as? TranslatableContents
                        if (step?.key == "brew.rootandremedy.step") step.args.firstOrNull() as? Component else null
                    }.chunked(2).forEach { pair ->
                        val names = Component.empty().append(pair.first())
                        if (pair.size == 2) names.append(", ").append(pair.last())
                        rows.add(names.withColor(CREAM))
                    }
                }
            }
            rows.add(word("tooltip.rootandremedy.place_remedy", SAGE))
            if (stack.has(RemedyComponents.dose) || oil != null || medicine.kind == "medicinal_tea") rows.add(word("tip.rootandremedy.bottle", SAGE))
            stack.get(RemedyComponents.maker)?.let { rows.add(word("tip.rootandremedy.maker", GOLD, it)) }
        }
        if (batch != null && medicine == null && own && (TeaBlend.cup(stack) || TeaBlend.jug(stack) || id.path == "teapot")) {
            val roast = TeaBlend.coffee(batch.recipe)
            val effect = KettleInfusions.effect(batch)
            when {
                roast != null && batch.quality >= Quality.STANDARD -> {
                    val speed = Caffeinated.speed(roast)
                    val ticks = Caffeinated.durationTicks(roast)
                    rows.add(if (speed > 0 && ticks > 0) word("tooltip.rootandremedy.caffeine", GREEN, speed, (ticks + 19) / 20)
                        else word("tip.rootandremedy.no_coffee", SAGE))
                }
                effect != null -> rows.add(word("tea.rootandremedy.benefit", GREEN,
                    Component.translatable(effect.descriptionId), effect.duration / 20))
                roast != null && batch.quality < Quality.STANDARD -> rows.add(word("note.rootandremedy.bitter", RED))
                else -> rows.add(word("tea.rootandremedy.plain", SAGE))
            }
            val tea = KettleInfusions.base(batch.recipe) ?: KettleInfusions.find(batch.recipe)
            if (tea != null && config.infusionHints.get()) extra {
                if (KettleInfusions.base(batch.recipe) != null) {
                    rows.add(word("tip.rootandremedy.next_tea", CREAM, Component.translatable("block.rootandremedy.${tea.herb}")))
                } else if (effect == null) rows.add(word("tip.rootandremedy.retry", 0xFFB26F))
                if (effect == null) {
                    KettleInfusions.effect(batch.copy(recipe = remedyId(tea.id), quality = Quality.REFINED))?.let {
                        rows.add(word("note.rootandremedy.unlock", GREEN, Component.translatable(it.descriptionId), it.duration / 20))
                    }
                }
                rows.add(word("note.rootandremedy.infusion", LAVENDER, Component.translatable("tea.rootandremedy.${tea.id}"), KettleInfusions.level(tea)))
                rows.add(word("note.rootandremedy.window", GOLD, KettleInfusions.window(tea) / 20f))
            }
        }
        if (dried || grind != null || herb) {
            if (dried && grind == null) rows.add(word(if (IngredientBridge.teaLeaf(stack) == TeaLeaf.GREEN)
                "tag.item.rootandremedy.green_leaves" else "tip.rootandremedy.dried", SAGE))
            if (grind != null) rows.add(word("tooltip.rootandremedy.ground", AQUA,
                Component.translatable("grind.rootandremedy.${grind.consistency.ordinal}"), grind.accuracy))
            val pages = GuidePayload.pages
            val suffix = "${id.namespace}/${id.path}"
            val drying = if (config.herbDetails.get() && !dried && grind == null)
                pages.firstOrNull { it.id.path == "dry/$suffix" } else null
            if (herb && !dried && grind == null) {
                rows.add(word("tip.rootandremedy.fresh", GREEN))
                if (!details && drying != null) rows.add(word("note.rootandremedy.hang", CREAM))
            }
            if (dried && grind != null) rows.add(word("note.rootandremedy.dried", SAGE))
            if (config.herbDetails.get() && (herb || GuidePayload.pages.isNotEmpty())) extra {
                if (herb) {
                    val species = if (id.path == "tea_cutting") "tea_leaf" else id.path
                    rows.add(word("tip.rootandremedy.range.$species", SAGE))
                    if (!dried && grind == null) PreparationRendering.basicHints(stack, rows)
                }
                drying?.lines?.forEach { rows.add(it.copy().withColor(AQUA)) }
                if (config.infusionHints.get() && config.kettleInfusions.get()) {
                    Infusion.entries.filter { it.herb == id.path || id.path in it.bases }.forEach { tea ->
                        if (pages.any { it.id.path.startsWith("tea/") && it.id.path.endsWith("/${tea.id}") })
                            rows.add(word("note.rootandremedy.infusion", LAVENDER,
                                Component.translatable("tea.rootandremedy.${tea.id}"), KettleInfusions.level(tea)))
                    }
                }
                if (grind == null) {
                    val step = pages.firstOrNull { it.id.path == "grind/$suffix" }?.lines?.firstOrNull()?.contents as? TranslatableContents
                    step?.args?.firstOrNull()?.let { rows.add(word("tip.rootandremedy.grind", AQUA, it)) }
                }
                if (config.recipePreviews.get()) pages.asSequence().filter { page ->
                    page.id.path.startsWith("brew/") && page.inputs.any { it.item == stack.item }
                }.take(2).forEach { rows.add(word("tip.rootandremedy.used", CREAM, it.stack.hoverName)) }
            }
        }
        if (more && !details) rows.add(word("tip.rootandremedy.shift", SAGE, Component.literal("Shift").withColor(GOLD)))
        val font = Minecraft.getInstance().font
        val maxWidth = (Minecraft.getInstance().window.guiScaledWidth / 2 - 20).coerceIn(120, 232)
        val fitted = rows.flatMap { row ->
            if (font.width(row) <= maxWidth) listOf(row) else buildList {
                var rest = row.string
                while (rest.isNotEmpty()) {
                    val fit = font.plainSubstrByWidth(rest, maxWidth)
                    val end = if (fit.length == rest.length) rest.length else
                        fit.lastIndexOf(' ').takeIf { it > 0 } ?: fit.length.coerceAtLeast(1)
                    add(Component.literal(rest.take(end)).withStyle(row.style))
                    rest = rest.drop(end).trimStart()
                }
            }
        }
        lines.addAll(minOf(1, lines.size), fitted)
    }
}

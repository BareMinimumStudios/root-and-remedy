package com.bareminimumstudios.rootandremedy

import com.bareminimumstudios.rootandremedy.apothecary.Infusion
import com.bareminimumstudios.rootandremedy.apothecary.OilRules
import com.bareminimumstudios.rootandremedy.apothecary.Coffee
import com.bareminimumstudios.rootandremedy.apothecary.Pollination
import me.fzzyhmstrs.fzzy_config.annotations.NonSync
import me.fzzyhmstrs.fzzy_config.annotations.RootConfig
import me.fzzyhmstrs.fzzy_config.annotations.ConfigDeprecated
import me.fzzyhmstrs.fzzy_config.annotations.Version
import me.fzzyhmstrs.fzzy_config.api.FileType
import me.fzzyhmstrs.fzzy_config.config.Config
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.collection.ValidatedStringMap
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedBoolean
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedString
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedEnum
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedDouble
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt
import kotlin.math.roundToInt

enum class BrewingMode {
    STANDALONE, COEXISTENCE, INTEGRATED, STRICT;

    val integrated get() = this == INTEGRATED || this == STRICT
}

enum class CoffeeSource { ROOT_AND_REMEDY, RUSTIC_DELIGHT, HERBAL_BREWS, SEPARATE }
enum class GoldenBeanSource { ROOT_AND_REMEDY, RUSTIC_DELIGHT, SEPARATE }

object CropRates {
    val defaults = mapOf(
        "chamomile" to 100, "calendula" to 90, "lavender" to 78, "echinacea" to 72,
        "yarrow" to 97, "mint" to 100, "sage" to 83, "thyme" to 95,
        "rosemary" to 72, "ginseng" to 40, "aloe_vera" to 65, "foxglove" to 65,
        "hibiscus" to 80, "ginger" to 57, "valerian" to 67, "nettle" to 100,
        "lemon_balm" to 95, "wormwood" to 78, "tea_leaf" to 62, "coffee_beans" to 52,
        "yerba_mate" to 61, "rooibos" to 73
    )
}

@RootConfig
@Version(17)
@Translatable.Name("Root & Remedy")
class RemedyConfig : Config(remedyId("config")) {
    @Translatable.Name("Show timing bar for ordinary drinks")
    var showKettleTimer = ValidatedBoolean(false)

    @Translatable.Name("Rest after a volatile stir in ticks")
    var volatilePause = ValidatedInt(14, 24, 0)

    @Translatable.Name("Minimum fold time for thick brews in ticks")
    var heavyPause = ValidatedInt(12, 24, 0)

    @Translatable.Name("Volatility needed for burst stirring")
    var volatilityThreshold = ValidatedInt(70, 101, 1)

    @Translatable.Name("Viscosity needed for slow folds")
    var viscosityThreshold = ValidatedInt(65, 101, 1)

    @Translatable.Name("Maximum extra ticks for easily dissolved ingredients")
    var dissolveGrace = ValidatedInt(11, 30, 0)

    @Translatable.Name("Maximum extra heat tolerance in degrees")
    var stableHeatGrace = ValidatedInt(5, 10, 0)

    @Translatable.Name("Accuracy lost on a missed mortar press")
    var pressPenalty = ValidatedInt(12, 50, 0)

    @Translatable.Name("Natural stirring and recoverable mistakes")
    var naturalMixing = ValidatedBoolean(true)

    @Translatable.Name("Extra stirring and handoff time in ticks")
    var mixingGrace = ValidatedInt(0, 16, 0)

    @Translatable.Name("Maximum practice bonus in ticks")
    var masteryGrace = ValidatedInt(5, 12, 0)

    @Translatable.Name("Condition restored per clean lap")
    var recoveryPerLap = ValidatedInt(3, 10, 0)

    @Translatable.Name("First difficulty with skimming (101 disables)")
    var skimDifficulty = ValidatedInt(20, 101, 1)

    @Translatable.Name("First difficulty with frequent skimming")
    var advancedDifficulty = ValidatedInt(60, 101, 1)

    @Translatable.Name("Standard circles between skims")
    var regularSkimLaps = ValidatedInt(3, 12, 2)

    @Translatable.Name("Advanced circles between skims")
    var advancedSkimLaps = ValidatedInt(2, 12, 2)

    @Translatable.Name("Grind grades between presses (zero disables)")
    var mortarPressEvery = ValidatedInt(2, 3, 0)

    @Translatable.Name("Accuracy restored by a successful press")
    var grindRecovery = ValidatedInt(6, 20, 0)

    @Translatable.Name("Correct cooling ticks per error removed (zero disables)")
    var coolingRecovery = ValidatedInt(4, 20, 0)

    @Translatable.Name("Extra distillation time in each direction")
    var netherwortTincture = ValidatedBoolean(true)
    var luminousTincture = ValidatedBoolean(true)
    var mineralTincture = ValidatedBoolean(true)
    @Translatable.Name("Mastery to distill honey into spirit")
    var spiritMastery = ValidatedInt(15, 100, 1)
    var reagentMastery = ValidatedInt(1, 100, 1)
    var reagentStageSeconds = ValidatedInt(3, 60, 3)
    var reagentWindowTicks = ValidatedInt(30, 30, 6)
    var exposureDeveloping = ValidatedBoolean(true)
    var createTinctureDraining = ValidatedBoolean(true)

    var cutGrace = ValidatedInt(0, 20, 0)

    @Translatable.Name("Extra station sound and particle cues")
    var stationFeedback = ValidatedBoolean(true)

    @Translatable.Name("Compact apothecary tooltips with Shift details")
    var layeredTooltips = ValidatedBoolean(true)

    @Translatable.Name("Always expand apothecary details")
    var expandedTooltips = ValidatedBoolean(false)

    @Translatable.Name("Show habitats and preparation hints")
    var herbDetails = ValidatedBoolean(true)

    @Translatable.Name("Compare recipe outcomes and show upcoming unlocks")
    var recipePreviews = ValidatedBoolean(true)

    @Translatable.Name("Sign newly prepared remedies and oils with the maker name")
    var recordMaker = ValidatedBoolean(false)

    @Translatable.Name("Explain why an oil cannot be applied")
    var explainOilFailures = ValidatedBoolean(true)

    @Translatable.Name("Explain missed holds and changes of rhythm")
    var practiceFeedback = ValidatedBoolean(true)

    @Translatable.Name("Show hive production estimates")
    var hiveEstimates = ValidatedBoolean(true)

    @Translatable.Name("Open the book only on the first visit per station type per session")
    var rememberStationHelp = ValidatedBoolean(true)

    @Translatable.Name("Show live mixing condition")
    var showCondition = ValidatedBoolean(true)

    @Translatable.Name("Show quality limit when a brew is capped")
    var showQualityLimit = ValidatedBoolean(true)

    @Translatable.Name("Preview medicinal tea requirements")
    var infusionHints = ValidatedBoolean(true)

    @Translatable.Name("Kettle infusions")
    var kettleInfusions = ValidatedBoolean(true)

    @Translatable.Name("Infusion mastery levels")
    var infusionLevels = ValidatedStringMap(Infusion.entries.associate { it.id to it.unlock },
        ValidatedString(""), ValidatedInt(15, 100, 1))

    @Translatable.Name("Infusion lift windows in ticks")
    var infusionWindows = ValidatedStringMap(Infusion.entries.associate { it.id to it.ticks },
        ValidatedString(""), ValidatedInt(30, 99, 10))

    @Translatable.Name("Infusion durations in seconds")
    var infusionSeconds = ValidatedStringMap(Infusion.entries.associate { it.id to it.seconds },
        ValidatedString(""), ValidatedInt(15, 300, 3))

    @Translatable.Name("Prefer Herbal Brews plants")
    @Translatable.Desc("Use Herbal Brews lavender, hibiscus, tea, yerba mate and rooibos where available. Existing plants are preserved.")
    var preferHerbalBrewsPlants = ValidatedBoolean(true)

    @Translatable.Name("Coffee bean source")
    @Translatable.Desc("Choose which raw bean and wild plant to use. Missing sources fall back to Root & Remedy. Separate keeps each mod independent. Restart after changing.")
    var coffeeSource = ValidatedEnum(CoffeeSource.ROOT_AND_REMEDY)

    @Translatable.Name("Golden bean source")
    @Translatable.Desc("Choose which golden bean and recipe to use. Separate keeps both recipes independent. Restart after changing.")
    var goldenBeanSource = ValidatedEnum(GoldenBeanSource.ROOT_AND_REMEDY)

    @Translatable.Name("Brewing mode")
    @Translatable.Desc("Coexistence shares common tags. Integrated adds partner recipes. Strict blocks vanilla brewing and restricts tagged potions. Restart after changing.")
    var brewingMode = ValidatedEnum(BrewingMode.STRICT)

    @Translatable.Name("Block vanilla brewing in Strict mode")
    @Translatable.Desc("Block vanilla potion outputs and restrict use of non-water vanilla potions. Turn off for tag-only restrictions.")
    var blockVanillaBrewing = ValidatedBoolean(true)

    @Translatable.Name("Restrict consumable use")
    @Translatable.Desc("In Strict mode, block direct use of restricted potions and items in the restricted_consumables tag.")
    var restrictConsumption = ValidatedBoolean(true)

    @Translatable.Name("Restrict enchantment rolls")
    @Translatable.Desc("Exclude enchantments in the restricted_enchantments tag from random enchantment rolls.")
    var restrictEnchantments = ValidatedBoolean(false)

    @Translatable.Name("Mastery experience scale")
    @Translatable.Desc("Experience needed for level two. Later levels follow a quadratic curve. Changing this preserves earned XP.")
    var masteryStep = ValidatedInt(25, 10000, 1)

    @Translatable.Name("Mastery XP percent")
    @Translatable.Desc("Full rate from level 20. Early levels ease into the bonus. 100 restores the original base rate.")
    var masteryRewardPercent = ValidatedInt(2000, 5000, 10)

    @NonSync
    @Translatable.Name("Reduced workstation motion")
    @Translatable.Desc("Cut directly to a steady workstation view, including while pouring and roasting.")
    var reducedStationMotion = ValidatedBoolean(false)

    @NonSync
    @Translatable.Name("High contrast workstation cues")
    var contrastCues = ValidatedBoolean(false)

    @Translatable.Name("Extra pressure time in ticks")
    @Translatable.Desc("Extend mortar and cauldron pressure prompts by up to one second. All players use the server value.")
    var pressureGrace = ValidatedInt(0, 20, 0)

    @Translatable.Name("Tool inputs per player per tick")
    @Translatable.Desc("Limit server targeting checks during mouse input bursts. Raise for high latency.")
    var toolSamplesPerTick = ValidatedInt(8, 64, 2)

    @Translatable.Name("Station reservation in seconds")
    @Translatable.Desc("Protect kettle batches, hive bottles, rack hooks and cauldron setup and collection. Zero allows sharing.")
    var stationReservationSeconds = ValidatedInt(30, 300, 0)

    @Translatable.Name("Mortar reservation in seconds")
    var mortarReservationSeconds = ValidatedInt(10, 300, 0)

    @Translatable.Name("Hive survey interval in seconds")
    @Translatable.Desc("How often each hive checks nearby flowers and settlers. Longer intervals reduce work in large apiaries.")
    var hiveSurveySeconds = ValidatedInt(10, 20, 5)

    @Translatable.Name("Grace period for flower shortages in seconds")
    var beeShortageSeconds = ValidatedInt(60, 600, 5)

    @Translatable.Name("Recipe memory")
    @Translatable.Desc("Recent successful batches checked for repetition. Zero disables repeat penalties.")
    var recipeMemory = ValidatedInt(6, 12, 0)

    @Translatable.Name("Repeat penalty percent")
    var repeatPenalty = ValidatedInt(18, 100, 0)

    @Translatable.Name("Mastery levels before a recipe stops granting XP")
    var recipeLifetime = ValidatedInt(25, 100, 15)

    @Translatable.Name("Levels per extra batch")
    var batchInterval = ValidatedInt(25, 100, 1)

    @Translatable.Name("Restrict potion projectiles in Strict mode")
    var restrictProjectiles = ValidatedBoolean(true)

    @Translatable.Name("Restrict potion offers in Strict mode")
    var restrictPotionTrades = ValidatedBoolean(true)

    @Translatable.Name("Replace restricted potion loot and witch drops in Strict mode")
    var restrictPotionLoot = ValidatedBoolean(true)

    @Translatable.Name("Ingredient identification")
    @Translatable.Desc("Use a book on a crop to check its growth and harvest method. Show shared herb names on substitutes.")
    var ingredientHints = ValidatedBoolean(true)

    @Translatable.Name("Allow partner ingredients through shared tags")
    var sharedIngredients = ValidatedBoolean(true)

    @Translatable.Name("Allow substitute base oils")
    @Translatable.Desc("Accept other base oils in place of pressed oil, including cooking oils.")
    var sharedBaseOils = ValidatedBoolean(false)

    @Translatable.Name("Allow prepared oilseeds")
    @Translatable.Desc("Accept tagged crushed seeds without using the mortar.")
    var sharedCrushedSeeds = ValidatedBoolean(false)

    @Translatable.Name("Allow substitute beeswax")
    @Translatable.Desc("Accept tagged wax without extracting it in a cauldron.")
    var sharedBeeswax = ValidatedBoolean(false)

    @Translatable.Name("Allow substitute golden beans")
    @Translatable.Desc("Allow tagged golden beans beyond our own and the selected coffee provider.")
    var sharedGoldenBeans = ValidatedBoolean(false)

    @Translatable.Name("Allow pre-dried tea")
    @Translatable.Desc("Accept prepared green, oolong and black tea from other mods without rack processing.")
    var sharedPreparedTea = ValidatedBoolean(false)

    @Translatable.Name("Allow substitute rare reagents")
    @Translatable.Desc("Accept tagged replacements for nether stars and netherite scrap in brews.")
    var sharedRareReagents = ValidatedBoolean(false)

    @Translatable.Name("Modded water buckets")
    @Translatable.Desc("Accept tagged water containers that return a known empty item at kettles and cauldrons.")
    var waterBuckets = ValidatedBoolean(true)

    @Translatable.Name("Modded milk buckets")
    @Translatable.Desc("Accept tagged milk containers for coffee and medicinal brewing.")
    var milkBuckets = ValidatedBoolean(true)

    @Translatable.Name("Temper & Tang wooden pails")
    @Translatable.Desc("Allow tagged wooden pails. Each pour uses one of their five uses.")
    var woodenPails = ValidatedBoolean(true)

    @Translatable.Name("Modded honey bottles")
    var honeyBottles = ValidatedBoolean(true)

    @Translatable.Name("Empty container overrides")
    @Translatable.Desc("Map a tagged filled item ID to its empty item ID if it has no suitable crafting remainder.")
    var emptyContainers = ValidatedStringMap(emptyMap<String, String>(), ValidatedString(""), ValidatedString(""))

    @Translatable.Name("Container hints")
    var containerHints = ValidatedBoolean(true)

    @Translatable.Name("Show filling containers")
    var showFillingContainers = ValidatedBoolean(true)

    @Translatable.Name("Scale medicine strength with brewing quality")
    @Translatable.Desc("Turn off for recipe-defined levels. Duration still follows quality.")
    var qualityMedicine = ValidatedBoolean(true)

    @Translatable.Name("Medicine level caps by recipe path")
    @Translatable.Desc("Levels 1-5. Unlisted recipes use one level above their base strength. Single-level effects scale in duration.")
    var medicineStrength = ValidatedStringMap(
        mapOf("fleetfoot" to 2, "quicksilver" to 3, "stoneguard" to 2, "resolute" to 3,
            "evergreen" to 3, "goldrush" to 3, "highstep" to 3),
        ValidatedString(""), ValidatedInt(2, 5, 1))

    @Translatable.Name("Scale oil strength with brewing quality")
    @Translatable.Desc("Turn off for recipe-defined levels. Charges still follow quality.")
    var qualityOils = ValidatedBoolean(true)

    @Translatable.Name("Oil maximum strength by effect")
    var oilStrength = ValidatedStringMap(OilRules.strengths, ValidatedString(""), ValidatedInt(2, 5, 1))

    @Translatable.Name("Enabled oils by effect")
    var enabledOils = ValidatedStringMap(OilRules.names.associateWith { true }, ValidatedString(""), ValidatedBoolean(true))

    @Translatable.Name("Arrow duration percent by effect (zero disables dipping)")
    var arrowDuration = ValidatedStringMap(OilRules.arrowPercent, ValidatedString(""), ValidatedInt(50, 300, 0))

    @Translatable.Name("New oil damage in quarter hearts per level")
    var oilDamage = ValidatedStringMap(OilRules.damage, ValidatedString(""), ValidatedInt(2, 20, 0))

    @Translatable.Name("Preservative chance per wear event (%)")
    var preservationChance = ValidatedInt(40, 100, 0)

    @Translatable.Name("Extra targets for penetrating arrows")
    var oilPiercing = ValidatedInt(1, 5, 1)

    @Translatable.Name("Frostbite freezing ticks per tick")
    var frostRate = ValidatedInt(6, 30, 3)

    @Translatable.Name("Bleed interval in ticks")
    var bleedInterval = ValidatedInt(30, 200, 10)

    @Translatable.Name("Repellent retreat speed percent")
    var retreatSpeed = ValidatedInt(110, 200, 10)

    @Translatable.Name("Weapon oil charge percent")
    var oilCharges = ValidatedInt(100, 300, 10)

    @Translatable.Name("Weapon oil duration percent")
    var oilDuration = ValidatedInt(100, 300, 10)

    @Translatable.Name("Bonus damage per oil level in quarter hearts")
    var oilBonusQuarterHearts = ValidatedInt(5, 20, 0)

    @Translatable.Name("Minimum ticks between melee oil triggers")
    var oilInterval = ValidatedInt(5, 40, 1)

    @Translatable.Name("Highlight available recipe ingredients")
    @Translatable.Desc("Check carried ingredients for the current batch while the station book is open.")
    var bookAvailability = ValidatedBoolean(true)

    @Translatable.Name("Recipe preparation checklist")
    @Translatable.Desc("Hover a book result to check mastery, supplies and collection tools.")
    var preparationChecklist = ValidatedBoolean(true)

    @NonSync
    @Translatable.Name("Rounded apothecary prompts")
    @Translatable.Desc("Use green, stepped corners for station captions, help and recipe cards.")
    var roundedPrompts = ValidatedBoolean(true)

    @NonSync
    @Translatable.Name("Contextual station help")
    @Translatable.Desc("Press H for the current task and controls. Disable to show just the key hints.")
    var stationNotes = ValidatedBoolean(true)

    @NonSync
    @Translatable.Name("Explain the next step")
    @Translatable.Desc("Show progress, corrections and the next action at the station.")
    var actionHints = ValidatedBoolean(true)

    @NonSync
    @Translatable.Name("Recipe supplies and preparation")
    @Translatable.Desc("Check water, fuel, collection tools and how to prepare each ingredient.")
    var supplyDetails = ValidatedBoolean(true)

    @NonSync
    @Translatable.Name("Station placement tips")
    var placementTips = ValidatedBoolean(true)

    @NonSync
    @Translatable.Name("Explain quality limits")
    @Translatable.Desc("Include the cause when a batch loses its chance at a higher grade.")
    var qualityReasons = ValidatedBoolean(true)

    @Translatable.Name("Protect station pickups")
    @Translatable.Desc("Leave results in the station if they would spill onto the ground.")
    var protectStationReturns = ValidatedBoolean(true)

    @Translatable.Name("Jade station progress")
    @Translatable.Desc("Show brewing stages, hive populations and drying times when Jade is installed.")
    var jadeStationStatus = ValidatedBoolean(true)

    @Translatable.Name("Jade station availability")
    @Translatable.Desc("Show whether you can use the station or individual rack hooks.")
    var jadeAvailability = ValidatedBoolean(true)

    @Translatable.Name("Show mastery-locked recipes")
    var bookLocks = ValidatedBoolean(true)

    @Translatable.Name("Remember recipe bookmarks")
    var bookBookmarks = ValidatedBoolean(true)

    @Translatable.Name("Adapt Rustic Delight roast recipes")
    @Translatable.Desc("Reload recipes after changing. Dark coffee uses dark roast and other coffee recipes use medium roast.")
    var adaptRoasts = ValidatedBoolean(true)

    @Translatable.Name("Allow coffee drink substitutions")
    var shareCoffee = ValidatedBoolean(true)

    @Translatable.Name("Use common ginger in Ube's Delight recipes")
    @Translatable.Desc("Reload recipes after changing.")
    var shareGinger = ValidatedBoolean(true)

    @Translatable.Name("Allow weapon oils against players")
    var oilPvp = ValidatedBoolean(true)

    @ConfigDeprecated("Converted to seconds in version 17")
    var medicineCooldown = ValidatedInt(240, 7200, 0)

    @Translatable.Name("Medicine cooldown (seconds)")
    @Translatable.Desc("Shared by tonics, tinctures, antidotes, salves and effective cauldron teas. Set to 0 to disable.")
    var medicineCooldownSeconds = ValidatedDouble(12.0, 360.0, 0.0)

    override fun update(deserializedVersion: Int) {
        if (deserializedVersion < 17) medicineCooldownSeconds.accept(medicineCooldown.get() / 20.0)
    }

    fun cooldownTicks(): Int {
        val seconds = medicineCooldownSeconds.get()
        return if (seconds <= 0.0) 0 else (seconds * 20).roundToInt().coerceAtLeast(1)
    }

    @Translatable.Name("Hive foraging radius")
    @Translatable.Desc("Maximum distance to loaded flowers. Hives look up to three blocks above and below.")
    var hiveRadius = ValidatedInt(12, 16, 3)

    @Translatable.Name("Minimum flowers")
    @Translatable.Desc("How many flowers a hive needs to attract bees and produce honey.")
    var minimumFlowers = ValidatedInt(4, 64, 1)

    @Translatable.Name("Natural colonization")
    @Translatable.Desc("Use real bees. Disable to release stored bees and use flower-based populations.")
    var naturalColonization = ValidatedBoolean(true)

    @Translatable.Name("Wild bee settlement")
    @Translatable.Desc("Invite adult wild bees without a home.")
    var wildBeeSettlement = ValidatedBoolean(true)

    @Translatable.Name("Bred bee settlement")
    @Translatable.Desc("Invite locally bred bees once they grow up and have no home.")
    var bredBeeSettlement = ValidatedBoolean(true)

    @Translatable.Name("Flower relocation")
    @Translatable.Desc("Sneak and feed an adult bee at the rear entrance to move it here, even if it already has a home.")
    var flowerRelocation = ValidatedBoolean(true)

    @Translatable.Name("Bee attraction radius")
    @Translatable.Desc("Maximum distance in blocks to invite a wild or bred bee. Only loaded bees are considered.")
    var beeAttractionRadius = ValidatedInt(16, 32, 4)

    @Translatable.Name("Time between arrivals")
    @Translatable.Desc("Minimum seconds between new settlers at each hive. Returning foragers keep their place.")
    var beeArrivalSeconds = ValidatedInt(30, 600, 5)

    @Translatable.Name("Outdoor hives")
    @Translatable.Desc("Require a clear path to open sky behind the hive. Disable for enclosed apiaries with a clear flight lane.")
    var requireOpenSky = ValidatedBoolean(true)

    @Translatable.Name("Bee size (%)")
    @Translatable.Desc("Percentage of vanilla bee size, including hitboxes. Use 100 to leave scaling to another mod.")
    var beeSize = ValidatedInt(75, 100, 25)

    @Translatable.Name("Bees per hive")
    @Translatable.Desc("Maximum colony size (3–20). A half-full colony works at half speed. New batches use the updated limit.")
    var hiveCapacity = ValidatedInt(Pollination.DEFAULT_CAPACITY, Pollination.MAX_CAPACITY, Pollination.MIN_CAPACITY)

    @Translatable.Name("Honey production speed")
    @Translatable.Desc("Percent of normal speed. Changes take effect on the next cycle.")
    var honeySpeed = ValidatedInt(100, 1000, 10)

    @Translatable.Name("Natural herb patches")
    @Translatable.Desc("Generate wild herbs in new chunks. Disable when a pack supplies its own herb patches.")
    var wildHerbs = ValidatedBoolean(true)

    @Translatable.Name("Crop growth chances")
    @Translatable.Desc("Chance per random tick to check for growth. Set a crop to zero to stop new patches, planting and growth.")
    var cropGrowth = ValidatedStringMap(CropRates.defaults, ValidatedString(""), ValidatedInt(100, 100, 0))

    @Translatable.Name("Allow bone meal on herbs")
    var herbBoneMeal = ValidatedBoolean(true)

    @Translatable.Name("Caffeine duration scale")
    @Translatable.Desc("60 keeps the listed durations, 30 halves them and 0 disables caffeine for every roast.")
    var caffeineSeconds = ValidatedInt(60, 600, 0)

    @Translatable.Name("Mining speed by roast")
    @Translatable.Desc("Bonus percent for light, medium and dark coffee, including milk and sweet versions. Zero disables that roast's effect.")
    var coffeeSpeed = ValidatedStringMap(Coffee.entries.associate { it.name.lowercase() to it.percent },
        ValidatedString(""), ValidatedInt(8, 100, 0))

    @Translatable.Name("Caffeine seconds by roast")
    @Translatable.Desc("Base duration in seconds for light, medium and dark coffee. Zero disables that roast's effect.")
    var coffeeDuration = ValidatedStringMap(Coffee.entries.associate { it.name.lowercase() to it.seconds },
        ValidatedString(""), ValidatedInt(90, 600, 0))

    @Translatable.Name("Log startup details")
    @Translatable.Desc("Write the mod version, loader and Kotlin version to the log at startup.")
    var logStartupDetails = ValidatedBoolean(true)

    override fun fileType() = FileType.JSON5
}

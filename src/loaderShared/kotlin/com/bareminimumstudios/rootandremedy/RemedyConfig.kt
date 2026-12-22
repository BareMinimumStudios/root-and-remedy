package com.bareminimumstudios.rootandremedy

import me.fzzyhmstrs.fzzy_config.annotations.RootConfig
import me.fzzyhmstrs.fzzy_config.annotations.Version
import me.fzzyhmstrs.fzzy_config.api.FileType
import me.fzzyhmstrs.fzzy_config.config.Config
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedBoolean
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt

@RootConfig
@Version(5)
@Translatable.Name("Root & Remedy")
class RemedyConfig : Config(remedyId("config")) {
    @Translatable.Name("Mastery experience scale")
    @Translatable.Desc("Experience needed for level two. Later levels follow a quadratic curve. Changing this preserves earned XP.")
    var masteryStep = ValidatedInt(25, 10000, 1)

    @Translatable.Name("Medicine cooldown")
    @Translatable.Desc("Ticks before a player may use another medicine. Twenty ticks make one second.")
    var medicineCooldown = ValidatedInt(240, 7200, 0)

    @Translatable.Name("Hive foraging radius")
    @Translatable.Desc("Maximum distance to loaded flowers. Hives look up to three blocks above and below.")
    var hiveRadius = ValidatedInt(12, 16, 3)

    @Translatable.Name("Minimum flowers")
    @Translatable.Desc("How many flowers a hive needs to start a new cycle.")
    var minimumFlowers = ValidatedInt(4, 64, 1)

    @Translatable.Name("Honey production speed")
    @Translatable.Desc("Percent of normal speed. Changes take effect on the next cycle.")
    var honeySpeed = ValidatedInt(100, 1000, 10)

    @Translatable.Name("Natural herb patches")
    @Translatable.Desc("Generate wild herbs in new chunks. Disable when a pack supplies its own herb patches.")
    var wildHerbs = ValidatedBoolean(true)

    @Translatable.Name("Log startup details")
    @Translatable.Desc("Write the mod version, loader and Kotlin version to the log at startup.")
    var logStartupDetails = ValidatedBoolean(true)

    override fun fileType() = FileType.JSON5
}

package com.bareminimumstudios.rootandremedy

import me.fzzyhmstrs.fzzy_config.annotations.RootConfig
import me.fzzyhmstrs.fzzy_config.annotations.Version
import me.fzzyhmstrs.fzzy_config.api.FileType
import me.fzzyhmstrs.fzzy_config.config.Config
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedBoolean
import net.minecraft.resources.ResourceLocation

@RootConfig
@Version(1)
@Translatable.Name("Root & Remedy")
class RemedyConfig : Config(ResourceLocation.fromNamespaceAndPath(MOD_ID, "config")) {
    @Translatable.Name("Log startup details")
    @Translatable.Desc("Write the mod version, loader and Kotlin version to the log at startup.")
    var logStartupDetails = ValidatedBoolean(true)

    override fun fileType() = FileType.JSON5
}

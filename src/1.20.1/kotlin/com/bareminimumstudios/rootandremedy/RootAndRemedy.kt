package com.bareminimumstudios.rootandremedy

import com.bareminimumstudios.rootandremedy.legacy.*
import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import net.minecraft.resources.ResourceLocation
import org.slf4j.LoggerFactory

fun remedyId(path: String): ResourceLocation = ResourceLocation(MOD_ID, path)

object RootAndRemedy {
    private val logger = LoggerFactory.getLogger(MOD_ID)
    lateinit var config: RemedyConfig
        private set

    val mode get() = if (::config.isInitialized) config.brewingMode.get() else BrewingMode.STRICT
    val preferHerbalBrewsPlants get() = !::config.isInitialized || config.preferHerbalBrewsPlants.get()
    val restrictEnchantments get() = ::config.isInitialized && config.restrictEnchantments.get()

    fun initialize(loader: String, version: String) {
        config = ConfigApi.registerAndLoadConfig(::RemedyConfig)
        if (config.logStartupDetails.get()) {
            logger.info("Root & Remedy {} loaded on {} with Kotlin {}", version, loader, KotlinVersion.CURRENT)
        }
    }
}

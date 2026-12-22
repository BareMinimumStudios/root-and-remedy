package com.bareminimumstudios.rootandremedy

import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import org.slf4j.LoggerFactory

object RootAndRemedy {
    private val logger = LoggerFactory.getLogger(MOD_ID)

    fun initialize(loader: String, version: String) {
        val config = ConfigApi.registerAndLoadConfig(::RemedyConfig)
        if (config.logStartupDetails.get()) {
            logger.info("Root & Remedy {} loaded on {} with Kotlin {}", version, loader, KotlinVersion.CURRENT)
        }
    }
}

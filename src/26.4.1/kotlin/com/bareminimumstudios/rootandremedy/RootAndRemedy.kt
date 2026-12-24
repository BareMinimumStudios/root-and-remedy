package com.bareminimumstudios.rootandremedy

import net.minecraft.resources.RegistryOps
import com.google.gson.JsonElement
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.Block
import net.minecraft.resources.ResourceKey
import net.minecraft.core.registries.Registries
import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import net.minecraft.resources.Identifier
import org.slf4j.LoggerFactory

fun remedyId(path: String): Identifier = Identifier.fromNamespaceAndPath(MOD_ID, path)

fun blockProperties(name: String, template: Block): BlockBehaviour.Properties =
    BlockBehaviour.Properties.ofFullCopy(template).setId(ResourceKey.create(Registries.BLOCK, remedyId(name)))

fun itemProperties(name: String): Item.Properties =
    Item.Properties().setId(ResourceKey.create(Registries.ITEM, remedyId(name)))

object RootAndRemedy {
    @Volatile lateinit var recipeOps: RegistryOps<JsonElement>
    private val logger = LoggerFactory.getLogger(MOD_ID)
    lateinit var config: RemedyConfig
        private set

    val mode get() = if (::config.isInitialized) config.brewingMode.get() else BrewingMode.COEXISTENCE
    val preferHerbalBrewsPlants get() = !::config.isInitialized || config.preferHerbalBrewsPlants.get()
    val restrictEnchantments get() = ::config.isInitialized && config.restrictEnchantments.get()

    fun initialize(loader: String, version: String) {
        config = ConfigApi.registerAndLoadConfig(::RemedyConfig)
        if (config.logStartupDetails.get()) {
            logger.info("Root & Remedy {} loaded on {} with Kotlin {}", version, loader, KotlinVersion.CURRENT)
        }
    }
}

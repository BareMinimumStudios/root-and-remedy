package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.fabricmc.api.ModInitializer
import net.fabricmc.loader.api.FabricLoader

object RootAndRemedyFabric : ModInitializer {
    override fun onInitialize() {
        val mod = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow()
        RootAndRemedy.initialize("Fabric", mod.metadata.version.friendlyString)
    }
}

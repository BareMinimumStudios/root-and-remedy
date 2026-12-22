package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RemedyCommands
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.remedyId
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries

object RootAndRemedyFabric : ModInitializer {
    override fun onInitialize() {
        RemedyComponents.types.forEach { (path, type) ->
            Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, remedyId(path), type)
        }
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ -> RemedyCommands.register(dispatcher) }
        val mod = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow()
        RootAndRemedy.initialize("Fabric", mod.metadata.version.friendlyString)
    }
}

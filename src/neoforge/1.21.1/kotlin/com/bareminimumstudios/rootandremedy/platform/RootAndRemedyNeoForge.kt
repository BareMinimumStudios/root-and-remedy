package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent

@Mod(MOD_ID)
class RootAndRemedyNeoForge(bus: IEventBus, container: ModContainer) {
    init {
        bus.addListener { event: FMLCommonSetupEvent ->
            event.enqueueWork {
                RootAndRemedy.initialize("NeoForge", container.modInfo.version.toString())
            }
        }
    }
}

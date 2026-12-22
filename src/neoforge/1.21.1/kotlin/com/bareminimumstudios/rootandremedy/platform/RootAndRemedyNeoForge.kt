package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RemedyCommands
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import java.util.function.Supplier
import net.minecraft.core.registries.Registries
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.registries.DeferredRegister

@Mod(MOD_ID)
class RootAndRemedyNeoForge(bus: IEventBus, container: ModContainer) {
    init {
        val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MOD_ID)
        RemedyComponents.types.forEach { (path, type) -> components.register(path, Supplier { type }) }
        components.register(bus)
        NeoForge.EVENT_BUS.addListener { event: RegisterCommandsEvent -> RemedyCommands.register(event.dispatcher) }
        bus.addListener { event: FMLCommonSetupEvent ->
            event.enqueueWork {
                RootAndRemedy.initialize("NeoForge", container.modInfo.version.toString())
            }
        }
    }
}

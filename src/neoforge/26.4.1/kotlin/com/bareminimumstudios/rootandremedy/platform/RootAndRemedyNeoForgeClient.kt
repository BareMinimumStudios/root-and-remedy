package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.client.LiquidTint
import com.bareminimumstudios.rootandremedy.client.PreparationProperty
import net.neoforged.neoforge.registries.DeferredRegister
import net.minecraft.client.core.registries.ClientRegistries
import com.bareminimumstudios.rootandremedy.client.stationRenderers
import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.client.RemedyViews
import com.bareminimumstudios.rootandremedy.client.PreparationRendering
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent

@Mod(value = MOD_ID, dist = [Dist.CLIENT])
class RootAndRemedyNeoForgeClient(bus: IEventBus) {
    init {
        val properties = DeferredRegister.create(ClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE, MOD_ID)
        properties.register("preparation") { -> PreparationProperty.codec }
        properties.register(bus)
        val tints = DeferredRegister.create(ClientRegistries.ITEM_TINT_SOURCE_TYPE, MOD_ID)
        tints.register("liquid") { -> LiquidTint.codec }
        tints.register(bus)
        val renderers = DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, MOD_ID)
        stationRenderers.forEach { (name, provider) -> renderers.register(name) { -> provider } }
        renderers.register(bus)
        bus.addListener { event: FMLClientSetupEvent -> event.enqueueWork { RemedyViews.register() } }
        NeoForge.EVENT_BUS.addListener { event: ItemTooltipEvent ->
            PreparationRendering.tooltip(event.itemStack, event.toolTip)
        }
    }
}

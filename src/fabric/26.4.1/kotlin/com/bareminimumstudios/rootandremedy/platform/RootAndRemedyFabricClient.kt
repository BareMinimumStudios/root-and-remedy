package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.client.LiquidTint
import com.bareminimumstudios.rootandremedy.client.PreparationProperty
import net.minecraft.core.Registry
import net.minecraft.client.core.registries.BuiltInClientRegistries
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.client.stationRenderers
import com.bareminimumstudios.rootandremedy.client.RemedyViews
import com.bareminimumstudios.rootandremedy.client.PreparationRendering
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking

object RootAndRemedyFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GuidePayload.TYPE) { payload, _ -> payload.receive() }
        RemedyViews.register()
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE,
            remedyId("preparation"), PreparationProperty.codec)
        Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, remedyId("liquid"), LiquidTint.codec)
        stationRenderers.forEach { (name, provider) ->
            Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, remedyId(name), provider)
        }
        ItemTooltipCallback.EVENT.register { stack, _, _, lines -> PreparationRendering.tooltip(stack, lines) }
    }
}

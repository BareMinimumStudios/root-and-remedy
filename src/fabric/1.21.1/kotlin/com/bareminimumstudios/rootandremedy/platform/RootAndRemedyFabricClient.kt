package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.herb.Herbs
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap
import net.minecraft.client.renderer.RenderType

object RootAndRemedyFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        for (name in Herbs.species) {
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), Herbs.block(name), Herbs.block("potted_$name"))
        }
    }
}

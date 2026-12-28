package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.client.AlembicRenderer
import com.bareminimumstudios.rootandremedy.client.CauldronRenderer
import com.bareminimumstudios.rootandremedy.client.HiveRenderer
import com.bareminimumstudios.rootandremedy.client.KettleRenderer
import com.bareminimumstudios.rootandremedy.client.MortarRenderer
import com.bareminimumstudios.rootandremedy.client.PreparationRendering
import com.bareminimumstudios.rootandremedy.client.RackRenderer
import com.bareminimumstudios.rootandremedy.client.RemedyDisplayRenderer
import com.bareminimumstudios.rootandremedy.client.RemedyViews
import com.bareminimumstudios.rootandremedy.client.ServingRenderer
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.fabricmc.fabric.api.client.model.loading.v1.FabricBakedModelManager
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers

object RootAndRemedyFabricClient : ClientModInitializer {
    override fun onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GuidePayload.TYPE) { client, _, buffer, _ ->
            val payload = GuidePayload.read(buffer)
            client.execute { payload.receive() }
        }
        PreparationRendering.registerHerbModels()
        RemedyViews.register()
        KettleRenderer.registerCups()
        TeaBlend.drinkware.forEach { ColorProviderRegistry.ITEM.register(KettleRenderer::tint, Medicine.item(it)) }
        Medicine.kinds.forEach { ColorProviderRegistry.ITEM.register(Medicine::tint, Medicine.item(it)) }
        ModelLoadingPlugin.register {
            it.addModels(*KettleRenderer.parts.toTypedArray())
            it.addModels(PreparationRendering.pestle, PreparationRendering.stirrer,
                PreparationRendering.bellowsBase, PreparationRendering.bellowsTop)
        }
        BlockEntityRenderers.register(PreparationStations.cauldron) {
            CauldronRenderer { id ->
                val models = Minecraft.getInstance().modelManager as FabricBakedModelManager
                models.getModel(id) ?: Minecraft.getInstance().modelManager.missingModel
            }
        }
        BlockEntityRenderers.register(PreparationStations.mortar) {
            MortarRenderer {
                val models = Minecraft.getInstance().modelManager as FabricBakedModelManager
                models.getModel(PreparationRendering.pestle) ?: Minecraft.getInstance().modelManager.missingModel
            }
        }
        BlockEntityRenderers.register(PreparationStations.kettle) {
            KettleRenderer { (Minecraft.getInstance().modelManager as FabricBakedModelManager).getModel(it) ?: Minecraft.getInstance().modelManager.missingModel }
        }
        BlockEntityRenderers.register(PreparationStations.display) { RemedyDisplayRenderer() }
        BlockEntityRenderers.register(PreparationStations.serving) {
            ServingRenderer { (Minecraft.getInstance().modelManager as FabricBakedModelManager).getModel(it) ?: Minecraft.getInstance().modelManager.missingModel }
        }
        BlockEntityRenderers.register(PreparationStations.alembic) { AlembicRenderer() }
        BlockEntityRenderers.register(PreparationStations.hive) { HiveRenderer() }
        BlockEntityRenderers.register(PreparationStations.rack) { RackRenderer() }
        ItemTooltipCallback.EVENT.register { stack, _, lines -> PreparationRendering.tooltip(stack, lines) }
        PreparationStations.blocks.keys.forEach {
            BlockRenderLayerMap.INSTANCE.putBlock(PreparationStations.block(it), RenderType.cutout())
        }
        for (name in Herbs.species) {
            BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), Herbs.block(name), Herbs.block("potted_$name"))
        }
    }
}

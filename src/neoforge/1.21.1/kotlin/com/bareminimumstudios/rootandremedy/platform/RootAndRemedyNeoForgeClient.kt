package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.client.AlembicRenderer
import com.bareminimumstudios.rootandremedy.client.CauldronRenderer
import com.bareminimumstudios.rootandremedy.client.HiveRenderer
import com.bareminimumstudios.rootandremedy.client.RemedyViews
import com.bareminimumstudios.rootandremedy.client.KettleRenderer
import com.bareminimumstudios.rootandremedy.client.MortarRenderer
import com.bareminimumstudios.rootandremedy.client.PreparationRendering
import com.bareminimumstudios.rootandremedy.client.RackRenderer
import com.bareminimumstudios.rootandremedy.client.RemedyDisplayRenderer
import com.bareminimumstudios.rootandremedy.client.ServingRenderer
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.model.ModelResourceLocation
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.neoforge.client.event.EntityRenderersEvent
import net.neoforged.neoforge.client.event.ModelEvent
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent

@Mod(value = MOD_ID, dist = [Dist.CLIENT])
class RootAndRemedyNeoForgeClient(bus: IEventBus) {
    init {
        bus.addListener { event: FMLClientSetupEvent ->
            event.enqueueWork {
                PreparationRendering.registerHerbModels()
                RemedyViews.register()
                KettleRenderer.registerCups()
            }
        }
        bus.addListener { event: RegisterColorHandlersEvent.Item ->
            TeaBlend.drinkware.forEach { event.register(KettleRenderer::tint, Medicine.item(it)) }
            Medicine.kinds.forEach { event.register(Medicine::tint, Medicine.item(it)) }
        }
        val pestle = ModelResourceLocation(PreparationRendering.pestle, "standalone")
        val tools = (KettleRenderer.parts + listOf(PreparationRendering.stirrer, PreparationRendering.bellowsBase,
            PreparationRendering.bellowsTop)).associateWith { ModelResourceLocation(it, "standalone") }
        bus.addListener { event: ModelEvent.RegisterAdditional ->
            event.register(pestle)
            tools.values.forEach { event.register(it) }
        }
        bus.addListener { event: EntityRenderersEvent.RegisterRenderers ->
            event.registerBlockEntityRenderer(PreparationStations.cauldron) {
                CauldronRenderer { Minecraft.getInstance().modelManager.getModel(tools.getValue(it)) }
            }
            event.registerBlockEntityRenderer(PreparationStations.mortar) {
                MortarRenderer { Minecraft.getInstance().modelManager.getModel(pestle) }
            }
            event.registerBlockEntityRenderer(PreparationStations.kettle) {
                KettleRenderer { Minecraft.getInstance().modelManager.getModel(tools.getValue(it)) }
            }
            event.registerBlockEntityRenderer(PreparationStations.display) { RemedyDisplayRenderer() }
            event.registerBlockEntityRenderer(PreparationStations.serving) {
                ServingRenderer { Minecraft.getInstance().modelManager.getModel(tools.getValue(it)) }
            }
            event.registerBlockEntityRenderer(PreparationStations.alembic) { AlembicRenderer() }
            event.registerBlockEntityRenderer(PreparationStations.hive) { HiveRenderer() }
            event.registerBlockEntityRenderer(PreparationStations.rack) { RackRenderer() }
        }
        NeoForge.EVENT_BUS.addListener { event: ItemTooltipEvent ->
            PreparationRendering.tooltip(event.itemStack, event.toolTip)
        }
    }
}

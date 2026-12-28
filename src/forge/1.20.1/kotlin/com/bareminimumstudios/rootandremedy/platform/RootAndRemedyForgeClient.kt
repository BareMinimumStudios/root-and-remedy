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
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import net.minecraft.client.Minecraft
import net.minecraftforge.client.event.EntityRenderersEvent
import net.minecraftforge.client.event.ModelEvent
import net.minecraftforge.client.event.RegisterColorHandlersEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.entity.player.ItemTooltipEvent
import net.minecraftforge.eventbus.api.IEventBus
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent

class RootAndRemedyForgeClient(bus: IEventBus) {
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
        val pestle = PreparationRendering.pestle
        val tools = (KettleRenderer.parts + listOf(PreparationRendering.stirrer, PreparationRendering.bellowsBase,
            PreparationRendering.bellowsTop)).associateWith { it }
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
        MinecraftForge.EVENT_BUS.addListener { event: ItemTooltipEvent ->
            PreparationRendering.tooltip(event.itemStack, event.toolTip)
        }
    }
}

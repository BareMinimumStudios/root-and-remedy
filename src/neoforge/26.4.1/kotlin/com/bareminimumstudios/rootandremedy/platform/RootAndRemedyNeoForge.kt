package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.station.Reagent
import net.minecraft.world.item.Items
import com.bareminimumstudios.rootandremedy.itemProperties
import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RemedyCommands
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Caffeinated
import com.bareminimumstudios.rootandremedy.apothecary.OilAilment
import com.bareminimumstudios.rootandremedy.apothecary.OilRules
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.compat.BrewingRestrictions
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.bareminimumstudios.rootandremedy.herb.HerbPatchFilter
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.HoneyVariety
import com.bareminimumstudios.rootandremedy.station.IngredientProperties
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.RemedyDisplayBlock
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.bareminimumstudios.rootandremedy.station.RemedyStations
import java.util.function.Supplier
import net.minecraft.core.registries.Registries
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.BlockItem
import net.minecraft.network.chat.Component
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FlowerPotBlock
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.ModContainer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.AddServerReloadListenersEvent
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent
import net.neoforged.neoforge.event.OnDatapackSyncEvent
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.network.PacketDistributor
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.registries.DeferredRegister

@Mod(MOD_ID)
class RootAndRemedyNeoForge(bus: IEventBus, container: ModContainer) {
    init {
        bus.addListener { event: RegisterPayloadHandlersEvent ->
            event.registrar("1").playToClient(GuidePayload.TYPE, GuidePayload.CODEC) { payload, _ -> payload.receive() }
        }
        NeoForge.EVENT_BUS.addListener { event: OnDatapackSyncEvent ->
            val packets = GuidePayload.create(event.playerList.server.registryAccess())
            event.relevantPlayers.forEach { player ->
                packets.forEach { PacketDistributor.sendToPlayer(player, it) }
            }
        }
        PreparationStations.remainder = { it.item.craftingRemainder?.create() ?: ItemStack.EMPTY }
        NeoForge.EVENT_BUS.addListener { event: PlayerInteractEvent.RightClickItem ->
            if (BrewingRestrictions.blockUse(event.entity, event.itemStack)) {
                event.cancellationResult = InteractionResult.FAIL
                event.isCanceled = true
            }
        }
        val placements = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, MOD_ID)
        placements.register("wild_herbs", Supplier { HerbPatchFilter.TYPE })
        placements.register(bus)
        val blocks = DeferredRegister.create(Registries.BLOCK, MOD_ID)
        val items = DeferredRegister.create(Registries.ITEM, MOD_ID)
        val effects = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID)
        effects.register("caffeinated", Supplier { Caffeinated() })
        OilRules.ailments.forEach { (key, color) ->
            effects.register(key, Supplier { OilAilment(key, color) })
        }
        effects.register(bus)
        items.register("tea_leaf", Supplier { Item(itemProperties("tea_leaf")) })
        TeaBlend.ingredients.forEach { name -> items.register(name, Supplier { Item(itemProperties(name)) }) }
        Reagent.entries.forEach { reagent -> items.register(reagent.id, Supplier { Item(itemProperties(reagent.id).stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)) }) }
        Medicine.kinds.forEach { kind ->
            val display = blocks.register(kind, Supplier { RemedyDisplayBlock(kind) })
            items.register(kind, Supplier { Medicine(kind, display.get()) })
        }
        NeoForge.EVENT_BUS.addListener { event: AddServerReloadListenersEvent ->
            event.addListener(remedyId("teablend"), TeaBlend.Loader())
            event.addListener(remedyId("brewrecipe"), BrewRecipe.Loader())
            event.addListener(remedyId("honeyvariety"), HoneyVariety.Loader())
        }
        PreparationStations.blocks.forEach { (name, create) ->
            val block = blocks.register(name, Supplier { create() })
            items.register(name, Supplier { PreparationStations.item(name, block.get()) })
        }
        val entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID)
        PreparationStations.entities.forEach { (name, create) -> entities.register(name, Supplier { create() }) }
        entities.register(bus)
        NeoForge.EVENT_BUS.addListener { event: AddServerReloadListenersEvent -> event.addListener(remedyId("ingredientproperties"), IngredientProperties.Loader()) }
        val emptyPot = Supplier { Blocks.FLOWER_POT as FlowerPotBlock }
        for (name in Herbs.species) {
            val herb = blocks.register(name, Supplier { Herbs.crop(name) })
            items.register(Herbs.plantingItem(name), Supplier { BlockItem(herb.get(), itemProperties(Herbs.plantingItem(name))) })
            blocks.register("potted_$name", Supplier { FlowerPotBlock(emptyPot, herb, Herbs.potProperties(name)) })
        }
        blocks.register(bus)
        items.register(bus)
        val tabs = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID)
        tabs.register("main", Supplier { CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rootandremedy"))
            .icon { ItemStack(PreparationStations.block("brewing_cauldron")) }
            .displayItems { _, output -> GuidePayload.populate(output) }.build() })
        tabs.register(bus)
        bus.addListener { event: BuildCreativeModeTabContentsEvent ->
            if (event.tabKey == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                PreparationStations.blocks.keys.forEach { event.accept(PreparationStations.block(it)) }
            }
            if (event.tabKey == CreativeModeTabs.NATURAL_BLOCKS) {
                if (!Herbs.usePartner("tea_leaf")) event.accept(Herbs.ingredient("tea_leaf"))
                TeaBlend.ingredients.forEach { event.accept(Medicine.item(it)) }
                Reagent.entries.forEach { event.accept(Medicine.item(it.id)) }
                Herbs.species.filterNot(Herbs::usePartner).forEach { event.accept(Herbs.block(it)) }
            }
        }
        val components = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MOD_ID)
        RemedyComponents.types.forEach { (path, type) -> components.register(path, Supplier { type }) }
        components.register(bus)
        NeoForge.EVENT_BUS.addListener { event: RegisterCommandsEvent -> RemedyCommands.register(event.dispatcher) }
        bus.addListener { event: FMLCommonSetupEvent ->
            event.enqueueWork {
                RemedyStations.register()
                RootAndRemedy.initialize("NeoForge", container.modInfo.version.toString())
            }
        }
    }
}

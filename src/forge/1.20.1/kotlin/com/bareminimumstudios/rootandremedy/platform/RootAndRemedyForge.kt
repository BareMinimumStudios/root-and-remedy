package com.bareminimumstudios.rootandremedy.platform

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RemedyCommands
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Caffeinated
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.OilAilment
import com.bareminimumstudios.rootandremedy.apothecary.OilRules
import com.bareminimumstudios.rootandremedy.compat.BrewingRestrictions
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.bareminimumstudios.rootandremedy.herb.HerbPatchFilter
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.HoneyVariety
import com.bareminimumstudios.rootandremedy.station.IngredientProperties
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.Reagent
import com.bareminimumstudios.rootandremedy.station.RemedyDisplayBlock
import com.bareminimumstudios.rootandremedy.station.RemedyStations
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import java.util.function.Supplier
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FlowerPotBlock
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.AddReloadListenerEvent
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent
import net.minecraftforge.event.OnDatapackSyncEvent
import net.minecraftforge.event.RegisterCommandsEvent
import net.minecraftforge.event.entity.player.PlayerInteractEvent
import net.minecraftforge.fml.ModList
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent
import net.minecraftforge.fml.loading.FMLEnvironment
import net.minecraftforge.network.NetworkDirection
import net.minecraftforge.network.NetworkRegistry
import net.minecraftforge.network.PacketDistributor
import net.minecraftforge.registries.DeferredRegister
import thedarkcolour.kotlinforforge.forge.MOD_BUS

@Mod(MOD_ID)
class RootAndRemedyForge {
    init {
        val bus = MOD_BUS
        if (FMLEnvironment.dist.isClient) RootAndRemedyForgeClient(bus)
        val channel = NetworkRegistry.newSimpleChannel(GuidePayload.TYPE, { "1" }, { it == "1" }, { it == "1" })
        channel.messageBuilder(GuidePayload::class.java, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(GuidePayload::write).decoder(GuidePayload::read)
            .consumerMainThread { guide, _ -> guide.receive() }.add()
        GuidePayload.send = { player, guide -> channel.send(PacketDistributor.PLAYER.with { player }, guide) }
        MinecraftForge.EVENT_BUS.addListener { event: OnDatapackSyncEvent ->
            val packets = GuidePayload.create(event.playerList.server.registryAccess())
            (event.player?.let(::listOf) ?: event.playerList.players).forEach { player ->
                packets.forEach { GuidePayload.send(player, it) }
            }
        }
        PreparationStations.remainder = { it.craftingRemainingItem }
        MinecraftForge.EVENT_BUS.addListener { event: PlayerInteractEvent.RightClickItem ->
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
        items.register("tea_leaf", Supplier { Item(Item.Properties()) })
        TeaBlend.ingredients.forEach { name -> items.register(name, Supplier { Item(Item.Properties()) }) }
        Reagent.entries.forEach { reagent -> items.register(reagent.id, Supplier { Item(Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)) }) }
        Medicine.kinds.forEach { kind ->
            val display = blocks.register(kind, Supplier { RemedyDisplayBlock() })
            items.register(kind, Supplier { Medicine(kind, display.get()) })
        }
        MinecraftForge.EVENT_BUS.addListener { event: AddReloadListenerEvent ->
            event.addListener(TeaBlend.Loader())
            event.addListener(BrewRecipe.Loader())
            event.addListener(HoneyVariety.Loader())
        }
        PreparationStations.blocks.forEach { (name, create) ->
            val block = blocks.register(name, Supplier { create() })
            items.register(name, Supplier { PreparationStations.item(name, block.get()) })
        }
        val entities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID)
        PreparationStations.entities.forEach { (name, create) -> entities.register(name, Supplier { create() }) }
        entities.register(bus)
        MinecraftForge.EVENT_BUS.addListener { event: AddReloadListenerEvent -> event.addListener(IngredientProperties.Loader()) }
        val emptyPot = Supplier { Blocks.FLOWER_POT as FlowerPotBlock }
        for (name in Herbs.species) {
            val herb = blocks.register(name, Supplier { Herbs.crop(name) })
            items.register(Herbs.plantingItem(name), Supplier { BlockItem(herb.get(), Item.Properties()) })
            blocks.register("potted_$name", Supplier { FlowerPotBlock(emptyPot, herb, Herbs.potProperties()) })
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
        MinecraftForge.EVENT_BUS.addListener { event: RegisterCommandsEvent -> RemedyCommands.register(event.dispatcher) }
        bus.addListener { event: FMLCommonSetupEvent ->
            event.enqueueWork {
                RemedyStations.register()
                RootAndRemedy.initialize("Forge", ModList.get().getModContainerById(MOD_ID).orElseThrow().modInfo.version.toString())
                for (name in Herbs.species) {
                    emptyPot.get().addPlant(remedyId(name)) { Herbs.block("potted_$name") }
                }
            }
        }
    }
}

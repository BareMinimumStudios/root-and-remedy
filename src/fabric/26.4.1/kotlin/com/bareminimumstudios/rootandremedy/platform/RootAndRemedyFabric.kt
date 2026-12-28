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
import net.fabricmc.api.ModInitializer
import net.fabricmc.fabric.api.biome.v1.BiomeModifications
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.event.player.UseItemCallback
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener
import net.fabricmc.fabric.api.resource.ResourceManagerHelper
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.core.Registry
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceKey
import net.minecraft.server.packs.PackType
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionResult
import net.minecraft.world.item.BlockItem
import net.minecraft.network.chat.Component
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab
import net.minecraft.world.item.CreativeModeTabs
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.FlowerPotBlock
import net.minecraft.world.level.levelgen.GenerationStep

object RootAndRemedyFabric : ModInitializer {
    override fun onInitialize() {
        UseItemCallback.EVENT.register { player, _, hand ->
            val stack = player.getItemInHand(hand)
            if (BrewingRestrictions.blockUse(player, stack)) InteractionResult.FAIL
            else InteractionResult.PASS
        }
        PayloadTypeRegistry.clientboundPlay().register(GuidePayload.TYPE, GuidePayload.CODEC)
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register { player, _ ->
            GuidePayload.create(player.registryAccess()).forEach { ServerPlayNetworking.send(player, it) }
        }
        PreparationStations.remainder = { stack ->
            stack.item.craftingRemainder?.create() ?: ItemStack.EMPTY
        }
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
            object : IngredientProperties.Loader(), IdentifiableResourceReloadListener {
                override fun getFabricId() = remedyId("ingredients")
            }
        )
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
            object : BrewRecipe.Loader(), IdentifiableResourceReloadListener {
                override fun getFabricId() = remedyId("brews")
            }
        )
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
            object : HoneyVariety.Loader(), IdentifiableResourceReloadListener {
                override fun getFabricId() = remedyId("honey")
            }
        )
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(
            object : TeaBlend.Loader(), IdentifiableResourceReloadListener {
                override fun getFabricId() = remedyId("tea")
            }
        )
        Registry.register(BuiltInRegistries.MOB_EFFECT, remedyId("caffeinated"), Caffeinated())
        OilRules.ailments.forEach { (key, color) ->
            Registry.register(BuiltInRegistries.MOB_EFFECT, remedyId(key), OilAilment(key, color))
        }
        Registry.register(BuiltInRegistries.ITEM, remedyId("tea_leaf"), Item(itemProperties("tea_leaf")))
        TeaBlend.ingredients.forEach { Registry.register(BuiltInRegistries.ITEM, remedyId(it), Item(itemProperties(it))) }
        Reagent.entries.forEach { Registry.register(BuiltInRegistries.ITEM, remedyId(it.id), Item(itemProperties(it.id).stacksTo(16).craftRemainder(Items.GLASS_BOTTLE))) }
        Medicine.kinds.forEach { kind ->
            val display = Registry.register(BuiltInRegistries.BLOCK, remedyId(kind), RemedyDisplayBlock(kind))
            Registry.register(BuiltInRegistries.ITEM, remedyId(kind), Medicine(kind, display))
        }
        PreparationStations.blocks.forEach { (name, create) ->
            val block = Registry.register(BuiltInRegistries.BLOCK, remedyId(name), create())
            Registry.register(BuiltInRegistries.ITEM, remedyId(name), PreparationStations.item(name, block))
        }
        PreparationStations.entities.forEach { (name, create) ->
            Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, remedyId(name), create())
        }
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, remedyId("main"), FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.rootandremedy"))
            .icon { ItemStack(PreparationStations.block("brewing_cauldron")) }
            .displayItems { _, output -> GuidePayload.populate(output) }.build())
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register { entries ->
            PreparationStations.blocks.keys.forEach { entries.accept(PreparationStations.block(it)) }
        }
        Registry.register(BuiltInRegistries.PLACEMENT_MODIFIER_TYPE, remedyId("wild_herbs"), HerbPatchFilter.TYPE)
        for (name in Herbs.species) {
            val id = remedyId(name)
            val herb = Registry.register(BuiltInRegistries.BLOCK, id, Herbs.crop(name))
            Registry.register(BuiltInRegistries.ITEM, remedyId(Herbs.plantingItem(name)), BlockItem(herb, itemProperties(Herbs.plantingItem(name))))
            Registry.register(BuiltInRegistries.BLOCK, remedyId("potted_$name"), FlowerPotBlock(herb, Herbs.potProperties(name)))
            BiomeModifications.addFeature(
                BiomeSelectors.tag(TagKey.create(Registries.BIOME, remedyId("has_herb/$name"))),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, remedyId("patch_$name"))
            )
        }
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.NATURAL_BLOCKS).register { entries ->
            if (!Herbs.usePartner("tea_leaf")) entries.accept(Herbs.ingredient("tea_leaf"))
            TeaBlend.ingredients.forEach { entries.accept(Medicine.item(it)) }
            Reagent.entries.forEach { entries.accept(Medicine.item(it.id)) }
            Herbs.species.filterNot(Herbs::usePartner).forEach { entries.accept(Herbs.block(it)) }
        }
        RemedyComponents.types.forEach { (path, type) ->
            Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, remedyId(path), type)
        }
        CommandRegistrationCallback.EVENT.register { dispatcher, _, _ -> RemedyCommands.register(dispatcher) }
        val mod = FabricLoader.getInstance().getModContainer(MOD_ID).orElseThrow()
        RemedyStations.register()
        RootAndRemedy.initialize("Fabric", mod.metadata.version.friendlyString)
    }
}

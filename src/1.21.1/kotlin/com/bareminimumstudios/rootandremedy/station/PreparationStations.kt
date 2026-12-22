package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour

object PreparationStations {
    val blocks = linkedMapOf(
        "mortar_and_pestle" to {
            Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE), Block.box(5.0, 0.0, 5.0, 11.0, 7.0, 11.0), ::Mortar)
        },
        "drying_rack" to {
            Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS), Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0), ::DryingRack, true)
        }
    )
    fun block(name: String): Block = BuiltInRegistries.BLOCK.get(remedyId(name))

    lateinit var mortar: BlockEntityType<Mortar>
        private set
    lateinit var rack: BlockEntityType<DryingRack>
        private set

    @Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS") // No vanilla data fixer exists for mod data.
    val entities: Map<String, () -> BlockEntityType<*>> = mapOf(
        "mortar_and_pestle" to {
            BlockEntityType.Builder.of(::Mortar, block("mortar_and_pestle")).build(null).also { mortar = it }
        },
        "drying_rack" to {
            BlockEntityType.Builder.of(::DryingRack, block("drying_rack")).build(null).also { rack = it }
        }
    )
}

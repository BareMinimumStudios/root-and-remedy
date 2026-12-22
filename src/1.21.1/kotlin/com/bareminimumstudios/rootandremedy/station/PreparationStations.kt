package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour

object PreparationStations {
    lateinit var remainder: (ItemStack) -> ItemStack

    val hives = listOf("wooden_hive", "mushroom_log_hive", "birch_hive")

    private fun hiveBlock() = Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.BEEHIVE),
        Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0), ::WoodenHive, true)

    val blocks = linkedMapOf(
        "mortar_and_pestle" to {
            Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE), Block.box(2.4, 0.0, 2.4, 13.6, 7.2, 13.6), ::Mortar)
        },
        "brewing_cauldron" to {
            Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON),
                Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0), ::BrewingCauldron, true)
        },
        "alembic" to {
            Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.COPPER_BLOCK),
                Block.box(0.0, 0.0, 3.0, 16.0, 10.0, 13.0), ::Alembic, true)
        },
        "drying_rack" to {
            Workstation(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS), Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0), ::DryingRack, true)
        }
    ).apply { hives.forEach { name -> put(name, ::hiveBlock) } }
    fun block(name: String): Block = BuiltInRegistries.BLOCK.get(remedyId(name))

    lateinit var mortar: BlockEntityType<Mortar>
        private set
    lateinit var cauldron: BlockEntityType<BrewingCauldron>
        private set
    lateinit var alembic: BlockEntityType<Alembic>
        private set
    lateinit var hive: BlockEntityType<WoodenHive>
        private set
    lateinit var rack: BlockEntityType<DryingRack>
        private set

    @Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS") // No vanilla data fixer exists for mod data.
    val entities: Map<String, () -> BlockEntityType<*>> = mapOf(
        "mortar_and_pestle" to {
            BlockEntityType.Builder.of(::Mortar, block("mortar_and_pestle")).build(null).also { mortar = it }
        },
        "wooden_hive" to {
            BlockEntityType.Builder.of(::WoodenHive, *hives.map(::block).toTypedArray()).build(null).also { hive = it }
        },
        "alembic" to {
            BlockEntityType.Builder.of(::Alembic, block("alembic")).build(null).also { alembic = it }
        },
        "brewing_cauldron" to {
            BlockEntityType.Builder.of(::BrewingCauldron, block("brewing_cauldron")).build(null).also { cauldron = it }
        },
        "drying_rack" to {
            BlockEntityType.Builder.of(::DryingRack, block("drying_rack")).build(null).also { rack = it }
        }
    )
}

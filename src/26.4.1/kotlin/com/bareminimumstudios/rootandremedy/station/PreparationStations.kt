package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.blockProperties
import com.bareminimumstudios.rootandremedy.itemProperties
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

open class FacingWorkstation(
    properties: BlockBehaviour.Properties, bounds: VoxelShape,
    factory: (BlockPos, BlockState) -> StationInventory, ticks: Boolean,
    private val eastWest: VoxelShape = bounds
) : Workstation(properties, bounds, factory, ticks) {
    init {
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(HORIZONTAL_FACING)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
        defaultBlockState().setValue(HORIZONTAL_FACING, context.horizontalDirection.opposite)

    override fun rotate(state: BlockState, rotation: Rotation): BlockState =
        state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)))

    override fun mirror(state: BlockState, mirror: Mirror) =
        rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)))

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext) =
        if (state.getValue(HORIZONTAL_FACING).axis == Direction.Axis.X) eastWest
        else super.getShape(state, level, pos, context)
}

object PreparationStations {
    lateinit var remainder: (ItemStack) -> ItemStack

    val hives = listOf("wooden_hive", "mushroom_log_hive", "birch_hive")

    private fun hiveBlock(name: String) = PairedStation(blockProperties(name, Blocks.BEEHIVE),
        Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0), ::WoodenHive, vertical = true)

    val blocks = linkedMapOf(
        "mortar_and_pestle" to {
            val half = 7 * Mortar.SCALE
            FacingWorkstation(blockProperties("mortar_and_pestle", Blocks.STONE),
                Block.box(8 - half, 0.0, 8 - half, 8 + half, 9 * Mortar.SCALE, 8 + half), ::Mortar, true)
        },
        "brewing_cauldron" to { CauldronBlock() },
        "alembic" to {
            PairedStation(blockProperties("alembic", Blocks.COPPER_BLOCK.weathering().unaffected()),
                Block.box(0.0, 0.0, 3.0, 16.0, 10.0, 13.0), ::Alembic, vertical = false)
        },
        "drying_rack" to {
            FacingWorkstation(blockProperties("drying_rack", Blocks.OAK_PLANKS), Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0), ::DryingRack, true,
                Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 16.0))
        }
    ).apply {
        hives.forEach { name -> put(name) { hiveBlock(name) } }
        TeaBlend.kettles.forEach { name -> put(name) {
            KettleBlock(blockProperties(name, Blocks.COPPER_BLOCK.weathering().unaffected()))
        } }
        TeaBlend.vessels.forEach { name -> put(name) {
            val properties = blockProperties(name, Blocks.DECORATED_POT)
            when (name) {
                "jug" -> TablewareBlock(properties, 4.25, 9.0)
                "tea_glass" -> CupBlock(properties, 5.0)
                in TeaBlend.cups -> CupBlock(properties)
                else -> TablewareBlock(properties, 5.5, 6.5)
            }
        } }
    }

    fun item(name: String, block: Block) = if (name in TeaBlend.cups) CupItem(block, name)
        else if (name == "jug" || name == "teapot") DrinkwareItem(block, name) else BlockItem(block, itemProperties(name).useBlockDescriptionPrefix())

    fun block(name: String): Block = BuiltInRegistries.BLOCK.getValue(remedyId(name))

    lateinit var display: BlockEntityType<RemedyDisplay>
        private set
    lateinit var kettle: BlockEntityType<TeaKettle>
        private set
    lateinit var serving: BlockEntityType<Serving>
        private set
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

    val entities: Map<String, () -> BlockEntityType<*>> = mapOf(
        "remedy_display" to {
            BlockEntityType<RemedyDisplay>(::RemedyDisplay, setOf(*Medicine.kinds.map(::block).toTypedArray())).also { display = it }
        },
        "tea_kettle" to {
            BlockEntityType<TeaKettle>(::TeaKettle, setOf(*TeaBlend.kettles.map(::block).toTypedArray())).also { kettle = it }
        },
        "serving" to {
            BlockEntityType<Serving>(::Serving, setOf(*TeaBlend.vessels.map(::block).toTypedArray())).also { serving = it }
        },
        "mortar_and_pestle" to {
            BlockEntityType<Mortar>(::Mortar, setOf(block("mortar_and_pestle"))).also { mortar = it }
        },
        "wooden_hive" to {
            BlockEntityType<WoodenHive>(::WoodenHive, setOf(*hives.map(::block).toTypedArray())).also { hive = it }
        },
        "alembic" to {
            BlockEntityType<Alembic>(::Alembic, setOf(block("alembic"))).also { alembic = it }
        },
        "brewing_cauldron" to {
            BlockEntityType<BrewingCauldron>(::BrewingCauldron, setOf(block("brewing_cauldron"))).also { cauldron = it }
        },
        "drying_rack" to {
            BlockEntityType<DryingRack>(::DryingRack, setOf(block("drying_rack"))).also { rack = it }
        }
    )
}

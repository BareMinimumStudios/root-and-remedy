package com.bareminimumstudios.rootandremedy.station

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

open class TablewareBlock(properties: Properties, size: Double, height: Double) : ServingBlock(properties, size, height) {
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

    override fun mirror(state: BlockState, mirror: Mirror): BlockState =
        rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)))

    // The renderer moves the whole vessel during placement and pouring.
    override fun getRenderShape(state: BlockState) = RenderShape.INVISIBLE
}

class CupBlock(properties: Properties, height: Double = 3.0) : TablewareBlock(properties, 3.0, height) {
    init {
        registerDefaultState(defaultBlockState().setValue(COUNT, 1))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(COUNT)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape =
        when (state.getValue(COUNT)) {
            3 -> service
            2 -> if (state.getValue(HORIZONTAL_FACING).axis == Direction.Axis.Z) pairX else pairZ
            else -> super.getShape(state, level, pos, context)
        }

    companion object {
        val COUNT: IntegerProperty = IntegerProperty.create("pieces", 1, 3)
        private val pairX = box(1.0, 0.0, 5.0, 15.0, 5.0, 11.0)
        private val pairZ = box(5.0, 0.0, 1.0, 11.0, 5.0, 15.0)
        private val service = box(1.0, 0.0, 1.0, 15.0, 7.0, 15.0)
    }
}

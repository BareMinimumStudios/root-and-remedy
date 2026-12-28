package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.legacy.*
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING

class CauldronBlock : Workstation(
    BlockBehaviour.Properties.copy(Blocks.CAULDRON),
    Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0), ::BrewingCauldron, true
) {
    init {
        // Preserve the tap orientation of cauldrons placed before facing was stored.
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.SOUTH))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(HORIZONTAL_FACING)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
        val level = context.level
        val pos = context.clickedPos
        val facing = context.horizontalDirection.opposite
        val front = pos.relative(facing)
        fun supported(at: BlockPos) = level.getBlockState(at).isFaceSturdy(level, at, Direction.UP)

        // Only the cauldron is placed. Leave the front surface free for the focused view.
        if (!level.worldBorder.isWithinBounds(front) || !level.hasChunkAt(front) ||
            !supported(pos.below()) || !supported(front.below()) ||
            !level.getBlockState(front).getCollisionShape(level, front).isEmpty || !level.getFluidState(front).isEmpty) {
            if (level.isClientSide) context.player?.displayClientMessage(Component.translatable("brew.rootandremedy.support"), true)
            return null
        }
        return defaultBlockState().setValue(HORIZONTAL_FACING, facing)
    }

    override fun rotate(state: BlockState, rotation: Rotation): BlockState =
        state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)))

    override fun mirror(state: BlockState, mirror: Mirror): BlockState =
        rotate(state, mirror.getRotation(state.getValue(HORIZONTAL_FACING)))
}

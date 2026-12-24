package com.bareminimumstudios.rootandremedy.station

import net.minecraft.world.level.LevelReader
import net.minecraft.util.RandomSource
import net.minecraft.world.level.ScheduledTickAccess
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.StringRepresentable
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.level.material.PushReaction
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

/** Existing worlds have no section property. Keep those stations intact until picked up. */
class PairedStation(
    properties: Properties, bounds: VoxelShape, factory: (BlockPos, BlockState) -> StationInventory,
    private val vertical: Boolean
) : Workstation(properties.pushReaction(PushReaction.IMMOVEABLE), bounds, factory, true) {
    enum class Section : StringRepresentable {
        SINGLE, BASE, END;
        override fun getSerializedName() = name.lowercase()
    }

    init {
        registerDefaultState(defaultBlockState().setValue(SECTION, Section.SINGLE).setValue(FACING, Direction.SOUTH))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(SECTION, FACING)
    }

    private fun offset(state: BlockState) = if (vertical) Direction.UP else facing(state).counterClockWise

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
        val level = context.level
        val state = defaultBlockState().setValue(SECTION, Section.BASE)
            .setValue(FACING, context.horizontalDirection.opposite)
        val next = context.clickedPos.relative(offset(state))
        val player = context.player
        if (level.isOutsideBuildHeight(next) || !level.worldBorder.isWithinBounds(next) ||
            !level.getBlockState(next).canBeReplaced() ||
            player != null && (!level.mayInteract(player, next) || !player.mayUseItemAt(next, offset(state), context.itemInHand)) ||
            !level.isUnobstructed(state.setValue(SECTION, Section.END), next, CollisionContext.empty())) return null
        // Overhangs need clearance but must never replace a neighbour or the ceiling.
        val base = context.clickedPos
        if (vertical) {
            if (!FlightLane.clear(level, base, state)) {
                if (level.isClientSide) player?.sendOverlayMessage(Component.translatable("hive.rootandremedy.lane"))
                return null
            }
            val front = base.relative(facing(state))
            if (level.getBlockState(front).isCollisionShapeFullBlock(level, front)) return null
            for (side in Direction.Plane.HORIZONTAL) {
                val adjacent = level.getBlockState(base.relative(side))
                if (expanded(adjacent) && (adjacent.block as PairedStation).vertical) return null
            }
        } else {
            for (above in listOf(base.above(), next.above())) {
                if (level.isOutsideBuildHeight(above) || !level.getBlockState(above).getCollisionShape(level, above).isEmpty) return null
            }
        }
        return state
    }

    override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, entity: LivingEntity?, stack: ItemStack) {
        if (state.getValue(SECTION) != Section.BASE) return
        val other = pos.relative(offset(state))
        if (!level.getBlockState(other).canBeReplaced() || !level.setBlock(other, state.setValue(SECTION, Section.END), UPDATE_ALL)) {
            level.removeBlock(pos, false)
        }
    }

    override fun updateShape(
        state: BlockState, level: LevelReader, ticks: ScheduledTickAccess, pos: BlockPos,
        direction: Direction, neighborPos: BlockPos, neighbor: BlockState, random: RandomSource
    ): BlockState {
        val section = state.getValue(SECTION)
        if (section == Section.SINGLE) return state
        val base = section == Section.BASE
        val toward = if (base) offset(state) else offset(state).opposite
        if (direction != toward) return state
        val expected = if (base) Section.END else Section.BASE
        return if (neighbor == state.setValue(SECTION, expected)) state else Blocks.AIR.defaultBlockState()
    }

    override fun playerWillDestroy(level: Level, pos: BlockPos, state: BlockState, player: Player): BlockState {
        if (level is ServerLevel && player.isCreative && state.getValue(SECTION) == Section.END) {
            val base = pos.relative(offset(state).opposite)
            if (level.getBlockState(base) == state.setValue(SECTION, Section.BASE)) {
                level.removeBlock(base, false)
            }
        }
        return super.playerWillDestroy(level, pos, state, player)
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): StationInventory? =
        if (state.getValue(SECTION) == Section.END) null else super.newBlockEntity(pos, state)

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
        if (!expanded(state)) return super.getShape(state, level, pos, context)
        if (vertical) return if (state.getValue(SECTION) == Section.BASE) FULL else CROWN
        return if (facing(state).axis == Direction.Axis.Z) WIDE else DEEP
    }

    override fun rotate(state: BlockState, rotation: Rotation): BlockState =
        state.setValue(FACING, rotation.rotate(facing(state)))

    override fun mirror(state: BlockState, mirror: Mirror): BlockState =
        if (vertical) rotate(state, mirror.getRotation(facing(state)))
        else state.setValue(FACING, mirror.mirror(offset(state)).clockWise)

    companion object {
        private val SECTION = EnumProperty.create("section", Section::class.java)
        private val FACING = BlockStateProperties.HORIZONTAL_FACING
        private val FULL = box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0)
        private val CROWN = box(0.5, 0.0, 0.5, 15.5, 15.5, 15.5)
        private val WIDE = box(0.0, 0.0, 1.0, 16.0, 15.5, 15.0)
        private val DEEP = box(1.0, 0.0, 0.0, 15.0, 15.5, 16.0)

        fun facing(state: BlockState) = if (state.hasProperty(FACING)) state.getValue(FACING) else Direction.SOUTH
        // Match the placed models. One scale per station preserves every cross section.
        fun scale(state: BlockState): Float = when {
            !expanded(state) -> 1f
            state.`is`(PreparationStations.block("alembic")) -> 2.12f
            state.`is`(PreparationStations.block("birch_hive")) -> 1.615f
            state.`is`(PreparationStations.block("mushroom_log_hive")) -> 1.35f
            else -> 1.22f
        }

        fun trunkLift(state: BlockState) =
            if (expanded(state) && state.`is`(PreparationStations.block("mushroom_log_hive"))) 1.7f else 0f

        fun extension(state: BlockState) = state.block is PairedStation && state.getValue(SECTION) == Section.END
        fun expanded(state: BlockState) = state.block is PairedStation && state.getValue(SECTION) != Section.SINGLE

        fun anchor(level: BlockGetter, pos: BlockPos): BlockPos {
            val state = level.getBlockState(pos)
            val block = state.block as? PairedStation ?: return pos
            if (state.getValue(SECTION) != Section.END) return pos
            val base = pos.relative(block.offset(state).opposite)
            return if (level.getBlockState(base) == state.setValue(SECTION, Section.BASE)) base else pos
        }
    }
}

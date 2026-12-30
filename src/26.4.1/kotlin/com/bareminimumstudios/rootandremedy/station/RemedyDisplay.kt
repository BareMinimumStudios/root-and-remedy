package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.blockProperties
import net.minecraft.world.level.redstone.Orientation
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.material.PushReaction
import net.minecraft.world.phys.BlockHitResult

class RemedyDisplayBlock(name: String) : FacingWorkstation(
    blockProperties(name, Blocks.DECORATED_POT).pushReaction(PushReaction.IMMOVEABLE).noLootTable(),
    box(2.0, 0.0, 2.0, 14.0, 5.0, 14.0), ::RemedyDisplay, false
) {
    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(CupBlock.COUNT)
    }

    override fun getRenderShape(state: BlockState) = RenderShape.INVISIBLE

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos) =
        level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)

    override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, block: Block, orientation: Orientation?, moving: Boolean) {
        if (!level.isClientSide && !canSurvive(state, level, pos)) level.removeBlock(pos, false)
    }

    override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
        if (level is ServerLevel) (level.getBlockEntity(pos) as? RemedyDisplay)?.place(level, stack)
    }
}

/** Store each original dose independently, including its quality, effects and partner components. */
class RemedyDisplay(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.display, pos, state, 3) {
    val count get() = items.count { !it.isEmpty }

    fun place(level: ServerLevel, stack: ItemStack) {
        items[0] = stack.copyWithCount(1)
        update(level)
    }

    private fun update(level: ServerLevel) {
        if (count == 0) {
            level.removeBlock(blockPos, false)
            return
        }
        level.setBlock(blockPos, blockState.setValue(CupBlock.COUNT, count), Block.UPDATE_ALL)
        publish(level)
    }

    fun add(level: ServerLevel, player: Player) {
        val held = player.mainHandItem
        if (count >= items.size || !held.`is`(blockState.block.asItem())) return
        items[count] = held.copyWithCount(1)
        if (!player.isCreative) held.shrink(1)
        sound(level, SoundEvents.DECORATED_POT.placeSound().orElseThrow().value(), 0.45f, 1.3f)
        update(level)
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        if (!player.mainHandItem.isEmpty) return
        if (count == 0 || !take(count - 1, player)) return
        sound(level, SoundEvents.BOTTLE_FILL, 0.32f, 1.35f)
        update(level)
    }
}

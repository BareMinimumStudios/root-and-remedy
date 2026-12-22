package com.bareminimumstudios.rootandremedy.herb

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.ItemLike
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext

class HerbBlock(properties: Properties) : CropBlock(properties) {
    override fun codec(): MapCodec<HerbBlock> = HERB_CODEC
    override fun getAgeProperty() = BlockStateProperties.AGE_3
    override fun getMaxAge() = 3
    override fun getBonemealAgeIncrease(level: Level) = 1
    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(BlockStateProperties.AGE_3)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext) =
        shapes[getAge(state)]

    override fun getBaseSeedId(): ItemLike = this

    override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean =
        state.`is`(Blocks.FARMLAND) || state.`is`(BlockTags.DIRT) ||
            (this === Herbs.block("aloe_vera") && state.`is`(BlockTags.SAND))

    override fun useWithoutItem(
        state: BlockState, level: Level, pos: BlockPos, player: Player, hit: BlockHitResult
    ): InteractionResult {
        if (!isMaxAge(state) || this === Herbs.block("ginseng")) return InteractionResult.PASS
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL
        if (!level.isClientSide) {
            val harvested = getStateForAge(1)
            if (!level.setBlock(pos, harvested, Block.UPDATE_ALL)) return InteractionResult.FAIL
            popResource(level, pos, ItemStack(this, 1 + level.random.nextInt(2)))
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, harvested))
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 1f)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    companion object {
        private val HERB_CODEC: MapCodec<HerbBlock> = simpleCodec(::HerbBlock)
        private val shapes = listOf(4.0, 7.0, 10.0, 14.0).map { Block.box(2.0, 0.0, 2.0, 14.0, it, 14.0) }
    }
}

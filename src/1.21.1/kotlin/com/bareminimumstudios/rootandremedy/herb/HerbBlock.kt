package com.bareminimumstudios.rootandremedy.herb

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.WorldGenRegion
import net.minecraft.util.RandomSource
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.tags.BlockTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.ItemLike
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext

class HerbBlock(
    properties: Properties, private val species: String = "", heights: List<Int> = listOf(4, 7, 10, 14)
) : CropBlock(properties) {
    private val shapes = heights.map { Block.box(2.0, 0.0, 2.0, 14.0, it.toDouble(), 14.0) }

    override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        val chance = Herbs.chance(species)
        if (chance == 100 || random.nextInt(100) < chance) super.randomTick(state, level, pos, random)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState? =
        if (Herbs.chance(species) > 0) super.getStateForPlacement(context) else null

    override fun isValidBonemealTarget(level: LevelReader, pos: BlockPos, state: BlockState) =
        RootAndRemedy.config.herbBoneMeal.get() && Herbs.chance(species) > 0 && super.isValidBonemealTarget(level, pos, state)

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

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
        // Decoration runs before skylight is populated. Keep normal crop checks once the chunk is live.
        if (level !is WorldGenRegion) return super.canSurvive(state, level, pos)
        val soil = pos.below()
        return mayPlaceOn(level.getBlockState(soil), level, soil)
    }

    override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean =
        state.`is`(Blocks.FARMLAND) || state.`is`(BlockTags.DIRT) ||
            (species == "aloe_vera" && state.`is`(BlockTags.SAND))

    override fun useItemOn(
        stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player,
        hand: InteractionHand, hit: BlockHitResult
    ): ItemInteractionResult {
        if (!stack.`is`(Items.BOOK) || !RootAndRemedy.config.ingredientHints.get()) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit)
        }
        if (!level.isClientSide) {
            val method = when {
                Herbs.chance(species) == 0 -> "disabled"
                species == "ginger" || species == "ginseng" -> "dig"
                species == "tea_leaf" -> "tea"
                species == "coffee_beans" -> "coffee"
                else -> "pick"
            }
            val stage = Component.translatable("crop.rootandremedy.stage", name, getAge(state) + 1, maxAge + 1)
            player.displayClientMessage(stage.append(Component.translatable("crop.rootandremedy.$method")), true)
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide)
    }

    override fun useWithoutItem(
        state: BlockState, level: Level, pos: BlockPos, player: Player, hit: BlockHitResult
    ): InteractionResult {
        if (!isMaxAge(state) || species == "ginseng" || species == "ginger" || Herbs.chance(species) == 0) return InteractionResult.PASS
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return InteractionResult.FAIL
        if (!level.isClientSide) {
            val harvested = getStateForAge(1)
            if (!level.setBlock(pos, harvested, Block.UPDATE_ALL)) return InteractionResult.FAIL
            val cutting = species == "tea_leaf" && player.isShiftKeyDown
            val harvest = when {
                cutting -> "tea_cutting"
                species == "coffee_beans" -> "coffee_cherry"
                else -> species
            }
            popResource(level, pos, ItemStack(Herbs.ingredient(harvest), if (cutting) 1 else 1 + level.random.nextInt(2)))
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, harvested))
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 1f)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    companion object {
        private val HERB_CODEC: MapCodec<HerbBlock> = simpleCodec { HerbBlock(it) }
    }
}

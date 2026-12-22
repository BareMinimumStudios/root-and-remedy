package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import net.minecraft.core.BlockPos
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.FlowerPotBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

// Both placement paths discard item components and would return a fresh plant on removal.
@Mixin(BlockItem::class)
abstract class PreparedIngredientMixin {
    @Inject(method = ["place"], at = [At("HEAD")], cancellable = true)
    private fun remedyPlant(context: BlockPlaceContext, result: CallbackInfoReturnable<InteractionResult>) {
        val stack = context.itemInHand
        if (stack.has(RemedyComponents.ground) || stack.get(RemedyComponents.dried) == true) {
            result.returnValue = InteractionResult.FAIL
        }
    }
}

@Mixin(FlowerPotBlock::class)
abstract class PreparedFlowerMixin {
    @Inject(method = ["useItemOn"], at = [At("HEAD")], cancellable = true)
    private fun remedyPot(
        stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player,
        hand: InteractionHand, hit: BlockHitResult, result: CallbackInfoReturnable<ItemInteractionResult>
    ) {
        if (stack.has(RemedyComponents.ground) || stack.get(RemedyComponents.dried) == true) {
            result.returnValue = ItemInteractionResult.FAIL
        }
    }
}

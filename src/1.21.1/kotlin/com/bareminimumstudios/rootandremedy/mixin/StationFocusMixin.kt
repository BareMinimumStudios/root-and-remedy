package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.StationFocus
import com.bareminimumstudios.rootandremedy.station.StationInventory
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.MultiPlayerGameMode
import net.minecraft.client.player.LocalPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.phys.BlockHitResult
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

@Mixin(MultiPlayerGameMode::class)
abstract class StationFocusMixin {
    @Inject(method = ["useItemOn"], at = [At("RETURN")])
    private fun remedyOpen(
        player: LocalPlayer, hand: InteractionHand, hit: BlockHitResult, result: CallbackInfoReturnable<InteractionResult>
    ) {
        val game = Minecraft.getInstance()
        if (game.screen != null || hand != InteractionHand.MAIN_HAND || !result.returnValue.consumesAction() ||
            player.isSpectator || !player.mayBuild() || player.isShiftKeyDown) return
        val station = player.level().getBlockEntity(hit.blockPos) as? StationInventory ?: return
        game.setScreen(StationFocus(station))
    }
}

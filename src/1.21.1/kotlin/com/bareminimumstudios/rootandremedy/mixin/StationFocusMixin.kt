package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.StationFocus
import com.bareminimumstudios.rootandremedy.station.PairedStation
import com.bareminimumstudios.rootandremedy.station.RemedyDisplay
import com.bareminimumstudios.rootandremedy.station.Serving
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.TeaKettle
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
    // Looking inside an idle kettle must not operate its lid.
    @Inject(method = ["useItemOn"], at = [At("HEAD")], cancellable = true)
    private fun inspectKettle(
        player: LocalPlayer, hand: InteractionHand, hit: BlockHitResult, result: CallbackInfoReturnable<InteractionResult>
    ) {
        val game = Minecraft.getInstance()
        if (game.screen != null || hand != InteractionHand.MAIN_HAND || !player.mainHandItem.isEmpty ||
            player.isSpectator || player.isShiftKeyDown || !player.mayBuild() || !player.canInteractWithBlock(hit.blockPos, 0.0)) return
        val kettle = player.level().getBlockEntity(hit.blockPos) as? TeaKettle ?: return
        game.setScreen(StationFocus(kettle))
        result.returnValue = InteractionResult.SUCCESS
    }

    @Inject(method = ["useItemOn"], at = [At("RETURN")])
    private fun remedyOpen(
        player: LocalPlayer, hand: InteractionHand, hit: BlockHitResult, result: CallbackInfoReturnable<InteractionResult>
    ) {
        val game = Minecraft.getInstance()
        if (game.screen != null || hand != InteractionHand.MAIN_HAND || !result.returnValue.consumesAction() ||
            player.isSpectator || !player.mayBuild() || player.isShiftKeyDown) return
        val station = player.level().getBlockEntity(PairedStation.anchor(player.level(), hit.blockPos)) as? StationInventory ?: return
        if (station is Serving || station is RemedyDisplay) return
        game.setScreen(StationFocus(station))
    }
}

package com.bareminimumstudios.rootandremedy.mixin

import net.minecraft.client.player.LocalPlayer
import com.bareminimumstudios.rootandremedy.client.StationFocus
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(Gui::class)
abstract class BrewingGuideMixin {
    @Inject(method = ["extractRenderState"], at = [At("HEAD")], cancellable = true)
    private fun remedyHud(callback: CallbackInfo) {
        if (Minecraft.getInstance().gui.screen() is StationFocus) callback.cancel()
    }

}

@Mixin(LocalPlayer::class)
abstract class StationMessageMixin {
    @Inject(method = ["sendOverlayMessage"], at = [At("HEAD")], cancellable = true)
    private fun remedyGuide(message: Component, callback: CallbackInfo) {
        val screen = Minecraft.getInstance().gui.screen() as? StationFocus
        val key = (message.contents as? TranslatableContents)?.key
        if (key == "brew.rootandremedy.status" || screen != null && key?.contains(".rootandremedy.") == true) {
            screen?.showHint(message)
            callback.cancel()
        }
    }
}

package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.StationFocus
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Gui
import net.minecraft.network.chat.Component
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(Gui::class)
abstract class BrewingGuideMixin {
    @Inject(method = ["setOverlayMessage"], at = [At("HEAD")])
    private fun remedyGuide(message: Component, animate: Boolean, callback: CallbackInfo) {
        (Minecraft.getInstance().screen as? StationFocus)?.showHint(message)
    }
}

package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.BrewingGuide
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.Gui
import net.minecraft.client.gui.GuiGraphics
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(Gui::class)
abstract class BrewingGuideMixin {
    @Inject(method = ["render"], at = [At("TAIL")])
    private fun remedyGuide(graphics: GuiGraphics, clock: DeltaTracker, callback: CallbackInfo) {
        BrewingGuide.draw(graphics, clock)
    }
}

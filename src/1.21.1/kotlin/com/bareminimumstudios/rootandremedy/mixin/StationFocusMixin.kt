package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.StationFocus
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.client.Camera
import net.minecraft.client.renderer.GameRenderer
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(GameRenderer::class)
abstract class StationFocusMixin {
    @ModifyReturnValue(method = ["getFov"], at = [At("RETURN")])
    private fun remedyFocus(fov: Double, camera: Camera, partial: Float, world: Boolean): Double =
        if (world) StationFocus.project(fov) else fov
}

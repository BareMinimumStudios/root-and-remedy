package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.StationFocus
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.client.Camera
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.GameRenderer
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(Camera::class)
abstract class WorkCameraMixin {
    @Shadow protected abstract fun setPosition(position: Vec3)
    @Shadow protected abstract fun setRotation(yaw: Float, pitch: Float)

    @Suppress("CAST_NEVER_SUCCEEDS")
    @Inject(method = ["setup"], at = [At("RETURN")])
    private fun remedyView(callback: CallbackInfo) {
        val screen = Minecraft.getInstance().screen as? StationFocus ?: return
        val camera = this as Camera
        val blend = screen.advanceCamera()
        setPosition(camera.position.lerp(screen.eye, blend.toDouble()))
        setRotation(Mth.rotLerp(blend, camera.yRot, screen.yaw), Mth.lerp(blend, camera.xRot, screen.pitch))
    }
}

@Mixin(GameRenderer::class)
abstract class WorkProjectionMixin {
    @ModifyReturnValue(method = ["getFov"], at = [At("RETURN")])
    private fun remedyLens(original: Double, camera: Camera, partial: Float, world: Boolean): Double {
        val screen = Minecraft.getInstance().screen as? StationFocus ?: return original
        return if (world) screen.fieldOfView(original) else original
    }

    @ModifyReturnValue(method = ["shouldRenderBlockOutline"], at = [At("RETURN")])
    private fun remedyOutline(original: Boolean) = original && Minecraft.getInstance().screen !is StationFocus

    @Inject(method = ["renderItemInHand"], at = [At("HEAD")], cancellable = true)
    private fun remedyHands(callback: CallbackInfo) {
        if (Minecraft.getInstance().screen is StationFocus) callback.cancel()
    }
}

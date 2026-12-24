package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.PreparedIngredients
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.renderer.item.ItemModelResolver
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.texture.SpriteContents
import net.minecraft.world.entity.ItemOwner
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(SpriteContents::class)
interface SpritePixels {
    @Accessor("originalImage")
    fun remedyPixels(): NativeImage
}

@Mixin(ItemModelResolver::class)
abstract class PreparedModelMixin {
    @Inject(method = ["updateForTopItem"], at = [At("RETURN")])
    private fun remedyResult(state: ItemStackRenderState, stack: ItemStack, context: ItemDisplayContext,
        level: Level?, owner: ItemOwner?, seed: Int, callback: CallbackInfo) {
        PreparedIngredients.apply(state, stack)
    }
}

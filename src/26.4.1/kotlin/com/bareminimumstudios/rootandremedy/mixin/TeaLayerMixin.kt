package com.bareminimumstudios.rootandremedy.mixin

import net.minecraft.client.renderer.item.ItemStackRenderState
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.gen.Accessor

@Mixin(ItemStackRenderState::class)
interface TeaLayerMixin {
    @Accessor("layers")
    fun remedyLayers(): Array<ItemStackRenderState.LayerRenderState>

    @Accessor("activeLayerCount")
    fun remedyCount(): Int
}

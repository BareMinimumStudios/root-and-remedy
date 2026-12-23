package com.bareminimumstudios.rootandremedy.mixin

import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.client.renderer.block.model.BlockElement
import net.minecraft.client.renderer.block.model.ItemModelGenerator
import net.minecraft.client.renderer.texture.SpriteContents
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(ItemModelGenerator::class)
abstract class TeaLayerMixin {
    @ModifyReturnValue(method = ["processFrames"], at = [At("RETURN")])
    private fun separateTeaLayers(elements: List<BlockElement>, layer: Int, texture: String, sprite: SpriteContents): List<BlockElement> {
        val id = sprite.name()
        if (layer == 0 || id.namespace != "rootandremedy" ||
            (id.path != "item/drink" && !id.path.startsWith("item/tea_floating/"))) return elements

        // These overlays sit on the ceramic sprite. Only the cup needs extruded edges.
        val surface = elements.firstOrNull() ?: return elements
        surface.from.z -= layer * 0.02f
        surface.to.z += layer * 0.02f
        return listOf(surface)
    }
}

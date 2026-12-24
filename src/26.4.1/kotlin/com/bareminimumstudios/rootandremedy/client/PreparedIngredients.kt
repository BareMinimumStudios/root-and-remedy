package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.IngredientPalette
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.mixin.SpritePixels
import com.bareminimumstudios.rootandremedy.mixin.TeaLayerMixin
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.client.renderer.special.SpecialModelRenderer
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.util.ARGB
import net.minecraft.util.RandomSource
import net.minecraft.world.item.ItemStack
import org.joml.Vector3fc
import java.util.WeakHashMap
import java.util.function.Consumer

object PreparedIngredients {
    private val previews = ThreadLocal<Pair<ItemStack, Float>>()
    private val samples = WeakHashMap<TextureAtlasSprite, IntArray>()

    fun withDrying(stack: ItemStack, progress: Float, draw: () -> Unit) {
        previews.set(stack to progress)
        try { draw() } finally { previews.remove() }
    }

    fun apply(state: ItemStackRenderState, stack: ItemStack) {
        val grade = stack.get(RemedyComponents.ground)?.consistency
        val progress = previews.get()?.takeIf { it.first === stack }?.second
            ?: if (stack.get(RemedyComponents.dried) == true) 1f else 0f
        if (grade == null && progress <= 0f) return
        val sprite = state.pickParticleMaterial(RandomSource.create(42L))?.sprite() ?: return
        val layers = state as TeaLayerMixin
        if (layers.remedyCount() != 1 || state.usesBlockLight()) return
        val layer = layers.remedyLayers().first()
        val source = samples.getOrPut(sprite) {
            val contents = sprite.contents()
            val image = (contents as SpritePixels).remedyPixels()
            IntArray(256) { i ->
                image.getPixel(i % 16 * contents.width() / 16, i / 16 * contents.height() / 16)
            }
        }
        val tint = layer.tintLayers().firstOrNull() ?: -1
        val pixels = if (tint == -1) source else IntArray(256) { ARGB.multiply(source[it], tint) }
        val output = if (grade == null) pixels else IngredientPalette.grind(pixels, grade.ordinal,
            BuiltInRegistries.ITEM.getKey(stack.item).hashCode())
        layer.setupSpecialModel(PreparedSprite, IntArray(256) {
            ARGB.srgbLerp(progress.coerceIn(0f, 1f), output[it], IngredientPalette.dry(output[it]))
        })
        state.setAnimated()
    }
}

private object PreparedSprite : SpecialModelRenderer<IntArray> {
    private val texture = Identifier.withDefaultNamespace("textures/block/white_concrete.png")

    override fun getExtents(consumer: Consumer<Vector3fc>) = Unit
    override fun extractArgument(stack: ItemStack): IntArray? = null

    override fun submit(pixels: IntArray?, pose: PoseStack, collector: SubmitNodeCollector,
                        light: Int, overlay: Int, foil: Boolean, outline: Int) {
        if (pixels == null) return
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(texture)) { transform, out ->
            for (i in pixels.indices) {
                val color = pixels[i]
                if (color ushr 24 == 0) continue
                val x = (i % 16) / 16f
                val y = (15 - i / 16) / 16f
                fun point(dx: Int, dy: Int, z: Float) {
                    out.addVertex(transform, x + dx / 16f, y + dy / 16f, z)
                        .setColor(color).setUv(0.5f, 0.5f).setOverlay(overlay).setLight(light)
                        .setNormal(transform, 0f, 0f, 1f)
                }
                val front = 8.5f / 16
                val back = 7.5f / 16
                point(0,0,front)
                point(1,0,front)
                point(1,1,front)
                point(0,1,front)
                point(0,1,back)
                point(1,1,back)
                point(1,0,back)
                point(0,0,back)
            }
        }
    }
}

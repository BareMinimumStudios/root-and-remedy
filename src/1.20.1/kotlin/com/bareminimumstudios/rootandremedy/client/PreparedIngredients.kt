package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.IngredientPalette
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.herb.HerbBlock
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.mixin.SpritePixels
import com.bareminimumstudios.rootandremedy.remedyId
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import java.util.WeakHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.color.item.ItemColors
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.block.model.BlockModel
import net.minecraft.client.renderer.block.model.FaceBakery
import net.minecraft.client.renderer.block.model.ItemModelGenerator
import net.minecraft.client.renderer.block.model.ItemOverrides
import net.minecraft.client.renderer.block.model.ItemTransforms
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.renderer.texture.DynamicTexture
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite
import net.minecraft.client.renderer.texture.SpriteContents
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection
import net.minecraft.client.resources.metadata.animation.FrameSize
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.client.resources.model.BlockModelRotation
import net.minecraft.client.resources.model.SimpleBakedModel
import net.minecraft.core.Direction
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FastColor
import net.minecraft.util.RandomSource
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack

/** Resource-pack aware fallback for ingredients supplied by Minecraft, datapacks and other mods. */
object PreparedIngredients {
    private data class Layer(val sprite: TextureAtlasSprite, val tint: Int)
    private data class Key(
        val item: ResourceLocation, val layers: List<Layer>, val variant: String, val transforms: ItemTransforms
    )
    private val sources = WeakHashMap<BakedModel, List<Layer>>()
    private val cache = LinkedHashMap<Key, PreparedModel>(64, 0.75f, true)
    private val generator = ItemModelGenerator()
    private val bakery = FaceBakery()
    private val template = BlockModel.fromString("""{"textures":{"layer0":"minecraft:item/paper"},"gui_light":"front"}""")
    private val random = RandomSource.create()
    // RenderType also caches by texture location. Recycle names as well as releasing GPU memory.
    private val slots = ArrayDeque<ResourceLocation>()
    private var sequence = 0

    fun reset() {
        cache.values.forEach { release(it) }
        sequence = 0
        slots.clear()
        cache.clear()
        sources.clear()
    }

    private fun release(model: PreparedModel) {
        val location = model.particleIcon.atlasLocation()
        if (location == InventoryMenu.BLOCK_ATLAS) return
        Minecraft.getInstance().textureManager.release(location)
        slots.addLast(location)
    }

    fun resolve(stack: ItemStack, base: BakedModel, colors: ItemColors): BakedModel {
        val grade = stack.get(RemedyComponents.ground)?.consistency
        val dried = stack.get(RemedyComponents.dried) == true
        if (grade == null && !dried) return base
        if ((stack.item as? BlockItem)?.block is HerbBlock || stack.`is`(Herbs.ingredient("tea_leaf")) || base is PreparedModel ||
            !RenderSystem.isOnRenderThread()) return base
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        val variant = if (grade == null) "dried" else grade.serializedName + if (dried) "_dried" else ""
        val layers = sources.getOrPut(base) {
            random.setSeed(42L)
            val faces = base.getQuads(null, null, random)
            faces.filter { it.direction == Direction.SOUTH }
                .map { Layer(it.sprite, it.tintIndex) }.distinct()
                .ifEmpty { listOf(Layer(base.particleIcon, -1)) }
        }
        val tinted = if (layers.none { it.tint >= 0 }) layers else layers.map {
            if (it.tint < 0) it else Layer(it.sprite, colors.getColor(stack, it.tint) or -0x1000000)
        }
        val key = Key(id, tinted, variant, base.transforms)
        cache[key]?.let { return it }

        val path = remedyId("item/prepared/${id.namespace}/${id.path}/$variant")
        val game = Minecraft.getInstance()
        val replacement = if (game.resourceManager.getResource(path.withPath("textures/${path.path}.png")).isPresent) {
            game.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(path).takeUnless {
                it.contents().name() == MissingTextureAtlasSprite.getLocation()
            }
        } else null
        val sprite = replacement ?: run {
            if (base.isCustomRenderer || tinted.any { it.sprite.contents().name() == MissingTextureAtlasSprite.getLocation() }) {
                return base
            }
            val size = tinted.maxOf { it.sprite.contents().width() }.coerceIn(1, 128)
            val source = sample(tinted, size)
            if (source.none { it ushr 24 > 0 }) return base
            val pixels = if (grade == null) source else IngredientPalette.grind(source, grade.ordinal, id.hashCode())
            val width = if (grade == null) size else 16
            val image = NativeImage(width, width, false)
            for (i in pixels.indices) {
                val color = if (dried) IngredientPalette.dry(pixels[i]) else pixels[i]
                image.setPixelRGBA(i % width, i / width, (color and 0xff00ff00.toInt()) or ((color and 255) shl 16) or ((color shr 16) and 255))
            }
            val location = slots.removeFirstOrNull() ?: remedyId("dynamic/ingredient/${sequence++}")
            val contents = SpriteContents(path, FrameSize(width, width), image, AnimationMetadataSection.EMPTY)
            game.textureManager.register(location, DynamicTexture(image))
            object : TextureAtlasSprite(location, contents, width, width, 0, 0) {
                override fun uvShrinkRatio() = 0f
            }
        }
        val generated = generator.generateBlockModel({ sprite }, template)
        val builder = SimpleBakedModel.Builder(generated, ItemOverrides.EMPTY, false).particle(sprite)
        for (element in generated.elements) {
            for ((direction, face) in element.faces) {
                builder.addUnculledFace(bakery.bakeQuad(element.from, element.to, face, sprite, direction,
                    BlockModelRotation.X0_Y0, element.rotation, element.shade, path))
            }
        }
        val model = PreparedModel(builder.build(), base.transforms)
        // A tint provider can produce an unbounded range of colors.
        if (cache.size >= 512) cache.remove(cache.keys.first())?.let(::release)
        cache[key] = model
        return model
    }

    private fun sample(layers: List<Layer>, size: Int): IntArray {
        val pixels = IntArray(size * size)
        for ((sprite, tint) in layers) {
            val contents = sprite.contents()
            val image = (contents as SpritePixels).remedyPixels()
            val w = contents.width()
            val h = contents.height()
            val columns = image.width / w
            val count = columns * (image.height / h)
            if (count == 0) continue
            // In 1.21.1 getUniqueFrames returns the sentinel 1 for a static sprite.
            val frame = if (count == 1) 0 else contents.uniqueFrames.filter { it in 0 until count }.findFirst().orElse(0)
            val x0 = frame % columns * w
            val y0 = frame / columns * h
            for (y in 0 until size) for (x in 0 until size) {
                val pixel = image.getPixelRGBA(x0 + x * w / size, y0 + y * h / size)
                if (pixel ushr 24 == 0) continue
                val color = FastColor.ARGB32.multiply((pixel and 0xff00ff00.toInt()) or ((pixel and 255) shl 16) or ((pixel shr 16) and 255), tint)
                val index = y * size + x
                val below = pixels[index]
                pixels[index] = if (below == 0 || color ushr 24 == 255) color else
                    FastColor.ARGB32.lerp((color ushr 24) / 255f, below, color) or -0x1000000
            }
        }
        return pixels
    }
}

class PreparedModel(base: BakedModel, private val display: ItemTransforms) : BakedModel by base {
    private val random = RandomSource.create()
    override fun getTransforms() = display
    override fun isGui3d() = false
    override fun usesBlockLight() = false

    fun draw(
        stack: ItemStack, context: ItemDisplayContext, left: Boolean, pose: PoseStack,
        buffers: MultiBufferSource, light: Int, overlay: Int
    ) {
        pose.pushPose()
        display.getTransform(context).apply(left, pose)
        pose.translate(-0.5, -0.5, -0.5)
        val type = RenderType.entityCutout(particleIcon.atlasLocation())
        val out = ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil())
        for (quad in getQuads(null, null, random)) {
            out.putBulkData(pose.last(), quad, 1f, 1f, 1f, light, overlay)
        }
        pose.popPose()
    }
}

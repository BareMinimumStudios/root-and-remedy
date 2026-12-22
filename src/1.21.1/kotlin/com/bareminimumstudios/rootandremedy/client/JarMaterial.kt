package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.Vessel
import com.bareminimumstudios.rootandremedy.remedyId
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.texture.TextureAtlasSprite

/** The original jar uses four shades of amber. Keep its pixel highlights while swapping
 * the base colour for the actual honey variety. Merge adjacent texels into strips once per atlas. */
internal object JarMaterial {
    val cover = remedyId("block/jar_cover")
    val honey = remedyId("block/jar_honey")
    val bottle = remedyId("block/potions_3")

    data class Strip(val left: Int, val right: Int, val row: Int, val value: Int)
    private var sprite: TextureAtlasSprite? = null
    private var strips = emptyList<Strip>()

    fun shading(texture: TextureAtlasSprite): List<Strip> {
        if (sprite === texture) return strips
        val source = remedyId("textures/block/jar_honey.png")
        val pattern = mutableListOf<Strip>()
        Minecraft.getInstance().resourceManager.open(source).use { stream ->
            NativeImage.read(stream).use { image ->
                // The glTF front panel is nine texels across with its origin at the lower left.
                fun brightness(x: Int, y: Int) = image.getPixelRGBA(
                    x * image.width / 32, (13 + y) * image.height / 32
                ) and 255
                for (row in 0..8) {
                    var left = 0
                    while (left < 9) {
                        val value = brightness(left, row)
                        var right = left + 1
                        while (right < 9 && brightness(right, row) == value) right++
                        pattern.add(Strip(left, right, row, value))
                        left = right
                    }
                }
            }
        }
        sprite = texture
        strips = pattern
        return strips
    }

    fun tone(color: Int, value: Int): Int {
        fun channel(n: Int) = if (value <= 207) n * value / 207 else n + (255 - n) * (value - 207) / 62
        return (channel(color shr 16 and 255) shl 16) or (channel(color shr 8 and 255) shl 8) or channel(color and 255)
    }

    fun tint(shape: Vessel) = when (shape) {
        Vessel.HONEY -> 0xfff2f8fa.toInt()
        Vessel.TINCTURE, Vessel.TONIC -> 0xffd5eaff.toInt()
        Vessel.OIL, Vessel.SALVE -> 0xfff6eadd.toInt()
        Vessel.ANTIDOTE, Vessel.INFUSION -> 0xffd4fff5.toInt()
        else -> 0xffbae2ff.toInt()
    }
}

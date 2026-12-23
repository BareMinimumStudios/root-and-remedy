package com.bareminimumstudios.rootandremedy.apothecary

import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DrinkwareTextureTest {
    private val items = File("src/main/resources/assets/rootandremedy/textures/item")
    private val sprigs = items.resolve("tea_floating").listFiles().orEmpty().filter { it.extension == "png" }

    private fun BufferedImage.visible(x: Int, y: Int) =
        x in 0 until width && y in 0 until height && getRGB(x, y) ushr 24 != 0

    @Test
    fun `cup garnishes lie low against the tea on the right`() {
        assertTrue(sprigs.isNotEmpty())
        for (mask in listOf("drink", "mug_drink", "tea_glass_drink")) {
            val liquid = ImageIO.read(items.resolve("$mask.png"))
            for (sprig in sprigs) {
                val image = ImageIO.read(sprig)
                var onTea = 0
                for (x in 0 until image.width) for (y in 0 until image.height) {
                    if (!image.visible(x, y)) continue
                    assertTrue(x in 6..11 && y in 2..6, "Garnish outside the rim area on ${sprig.name}")
                    if (liquid.visible(x, y)) onTea++
                }
                assertTrue(onTea >= 3, "${sprig.name} barely touches $mask")
            }
        }
    }

    @Test
    fun `cup handles stay open and the wall continues below the garnish`() {
        for (vessel in listOf("teacup", "mug", "tea_glass")) {
            val image = ImageIO.read(items.resolve("$vessel.png"))
            assertTrue((5..10).all { image.visible(11, it) }, "Gap on the right side of $vessel")
            for (x in 12..13) for (y in 8..9) {
                assertFalse(image.visible(x, y), "Filled handle on $vessel")
                assertTrue(image.visible(x, 7) && image.visible(x, 10) && image.visible(14, y),
                    "Broken handle on $vessel")
            }
        }
    }

    @Test
    fun `tea glass has single pixel walls and a clear center`() {
        val glass = ImageIO.read(items.resolve("tea_glass.png"))
        val liquid = ImageIO.read(items.resolve("tea_glass_drink.png"))
        for (y in 8..11) {
            assertTrue(glass.visible(1, y) && glass.visible(11, y))
            for (x in 2..10) {
                assertFalse(glass.visible(x, y))
                assertTrue(liquid.visible(x, y))
            }
        }
    }

    @Test
    fun `pitcher garnishes rest above the glass`() {
        val base = ImageIO.read(items.resolve("jug.png"))
        for (sprig in sprigs) {
            val image = ImageIO.read(items.resolve("tea_${sprig.name}"))
            var attached = false
            for (x in 0 until image.width) for (y in 0 until image.height) {
                if (!image.visible(x, y)) continue
                assertFalse(base.visible(x, y), "Garnish overlaps glass at $x,$y on ${sprig.name}")
                assertTrue(x in 0..5 && y in 0..3, "Clipped garnish on ${sprig.name}")
                if (base.visible(x, y + 1)) attached = true
            }
            assertTrue(attached, "Detached ${sprig.name} on jug")
        }
    }

    @Test
    fun `drinks leave a continuous border around the opening`() {
        for ((vessel, mask) in mapOf("teacup" to "drink", "mug" to "mug_drink", "jug" to "jug_drink")) {
            val base = ImageIO.read(items.resolve("$vessel.png"))
            val liquid = ImageIO.read(items.resolve("$mask.png"))
            for (x in 0 until liquid.width) for (y in 0 until liquid.height) {
                if (!liquid.visible(x, y)) continue
                assertTrue(base.visible(x, y) && base.visible(x - 1, y) && base.visible(x + 1, y) &&
                    base.visible(x, y - 1) && base.visible(x, y + 1), "Broken $vessel rim at $x,$y")
            }
        }
    }
}

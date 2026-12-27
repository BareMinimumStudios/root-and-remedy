package com.bareminimumstudios.rootandremedy.client

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import net.minecraft.client.gui.GuiGraphicsExtractor

/** Keep guidance on the working surface, in the same coordinate space as the tool. */
internal object BrewingGuide {
    fun pointer(g: GuiGraphicsExtractor, x: Int, y: Int, color: Int) {
        for (i in 0..3) {
            g.fill(x - 5 + i, y + i, x + 6 - i, y + i + 3, 0xff261912.toInt())
        }
        for (i in 0..3) g.fill(x - 4 + i, y + i + 1, x + 5 - i, y + i + 2, color)
    }

    fun trail(g: GuiGraphicsExtractor, angle: Double, direction: Int, scale: Double, color: Int,
              project: (Double, Double, Double) -> Pair<Double, Double>) {
        val radius = if (scale < 1.0) 2.65 * scale else 3.6
        val height = if (scale < 1.0) 4.64 * scale else 13.92
        for (i in 4 downTo 0) {
            val a = angle - direction * i * 0.24
            val (px, py) = project(8 + cos(a) * radius, height, 8 + sin(a) * radius)
            val x = px.roundToInt()
            val y = py.roundToInt()
            val r = if (i == 0) 2 else 1
            g.fill(x-r-1, y-r-1, x+r+1, y+r+1, 0x99261912.toInt())
            g.fill(x-r, y-r, x+r, y+r, if (i == 0) color else 0xcfffe6a2.toInt())
        }
    }
}

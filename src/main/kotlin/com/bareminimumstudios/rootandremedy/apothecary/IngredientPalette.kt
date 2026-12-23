package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs

/** Colors are ARGB. Leave the source sprite untouched, including its transparent border. */
object IngredientPalette {
    private fun red(c: Int) = c ushr 16 and 255
    private fun green(c: Int) = c ushr 8 and 255
    private fun blue(c: Int) = c and 255
    private fun light(c: Int) = (red(c) * 27 + green(c) * 58 + blue(c) * 15) / 100
    private fun rgb(r: Int, g: Int, b: Int) =
        -0x1000000 or (r.coerceIn(0, 255) shl 16) or (g.coerceIn(0, 255) shl 8) or b.coerceIn(0, 255)

    fun dry(c: Int): Int {
        if (c ushr 24 == 0) return c
        val grey = light(c) * 40 / 100
        val muted = rgb(red(c) / 2 + grey + 17, green(c) / 2 + grey + 9, blue(c) / 2 + grey + 4)
        return (c and -0x1000000) or (muted and 0xffffff)
    }

    // The lettered chips retain the second color of the source, even in fine powder.
    private val shapes = listOf(
        listOf(".........54", "....c4..432..4", "...4b2..321.32", "..32..54...21", ".5...4ba..543",
            ".43..321.44321", "..21....321..3", "....54.43..cb2", ".3.432.32.4ba", "..321..1..21", ".......2"),
        listOf(".....4...c", "...3...5b3..4", "....4c.43..32", "..5.3b244.5..3", ".43a2435c3421",
            "...32543b234.2", ".4.2b33243a21", "2..22132122..3", "....1..2...1"),
        listOf(".......55", ".....554c4", "....4544453", "...44c445433.3", "..34454433332",
            "..43b43333322", ".2333323232212", "2.1222222111..1", "...1......2")
    )

    private fun leaf(c: Int) = green(c) > red(c) && green(c) > blue(c)
    private fun contrast(a: Int, b: Int) =
        abs(red(a) - red(b)) + abs(green(a) - green(b)) + abs(blue(a) - blue(b))

    private fun shade(c: Int, amount: Int) = rgb(red(c) + amount, green(c) + amount, blue(c) + amount)

    fun grind(pixels: IntArray, grade: Int, seed: Int): IntArray {
        val visible = pixels.filter { it ushr 24 >= 32 }.sortedBy(::light)
        if (visible.isEmpty()) return IntArray(256)
        // A small colored flower can sit above a much larger mass of green foliage.
        val flowers = visible.filterNot(::leaf)
        val main = if (flowers.size * 7 >= visible.size) flowers else visible
        val center = main[main.size / 2]
        val flecks = visible.filter { contrast(it, center) > 110 }
        val accent = flecks.ifEmpty { visible }
        val rows = shapes[grade]
        val result = IntArray(256)
        for ((row, line) in rows.withIndex()) {
            for ((column, mark) in line.withIndex()) {
                if (mark == '.') continue
                val x = if (seed and 1 == 0) 1 + column else 14 - column
                val y = 13 - rows.size + row
                val noise = (seed + 37 * x + 17 * y + 7 * x * y) and 255
                val chip = mark >= 'a' || mark in '3'..'4' && noise % 11 == 0
                val ramp = if (chip) accent else main
                val tone = when {
                    mark >= 'a' -> 1 + (mark - 'a')
                    else -> mark - '1'
                }
                val index = ((tone * 21 + 7 + noise % 9) * (ramp.size - 1)) / 100
                val relief = (tone - 2) * 16 + noise % 9 - 4
                result[y * 16 + x] = shade(ramp[index], relief)
            }
        }
        return result
    }
}

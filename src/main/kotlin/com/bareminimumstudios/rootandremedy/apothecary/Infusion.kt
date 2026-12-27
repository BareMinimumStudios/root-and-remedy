package com.bareminimumstudios.rootandremedy.apothecary

enum class Infusion(val id: String, val herb: String, val unlock: Int, val ticks: Int, val seconds: Int, vararg val bases: String) {
    CALM("meadow_calm", "lavender", 15, 32, 5, "chamomile"),
    STRIDE("mint_stride", "mint", 30, 26, 18, "green_leaf", "green_tea"),
    FOCUS("ginger_focus", "ginger", 45, 22, 24, "black_tea");

    fun grade(level: Int, required: Int, late: Int, window: Int) = when {
        level < required || late !in 0..window -> Quality.STANDARD
        level >= minOf(100, required + 25) && late * 2 <= window -> Quality.MASTERWORK
        level >= minOf(100, required + 10) && late * 4 <= window * 3 -> Quality.SUPERIOR
        else -> Quality.REFINED
    }
}

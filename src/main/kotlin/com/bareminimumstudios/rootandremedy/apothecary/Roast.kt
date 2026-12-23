package com.bareminimumstudios.rootandremedy.apothecary

/** Loaded ticks with a heat source. The first crack opens the light roast window. */
enum class Roast(val ticks: Int, val item: String, val tint: Int) {
    RAW(0, "coffee_beans", 0xabb575),
    LIGHT(80, "light_roast", 0xd59451),
    MEDIUM(140, "roasted_coffee", 0x995332),
    DARK(200, "dark_roast", 0x582d26),
    BURNT(260, "burnt_coffee", 0x2c2526);

    val next get() = entries.getOrNull(ordinal + 1)

    companion object {
        const val CAPACITY = 3
        fun at(ticks: Int) = entries.last { ticks >= it.ticks }
    }
}

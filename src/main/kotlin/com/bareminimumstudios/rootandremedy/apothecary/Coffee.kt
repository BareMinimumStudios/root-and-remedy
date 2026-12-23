package com.bareminimumstudios.rootandremedy.apothecary

enum class Coffee(val plain: String, val milk: String, val sweet: String, val percent: Int, val seconds: Int) {
    LIGHT("light_coffee", "light_milk_coffee", "light_sweet_coffee", 6, 120),
    MEDIUM("coffee", "milk_coffee", "sweet_coffee", 8, 90),
    DARK("dark_coffee", "dark_milk_coffee", "dark_sweet_coffee", 12, 45);

    companion object {
        private val drinks = buildMap {
            for (coffee in Coffee.entries) {
                put(coffee.plain, coffee)
                put(coffee.milk, coffee)
                put(coffee.sweet, coffee)
            }
        }

        fun of(drink: String) = drinks[drink]
    }
}

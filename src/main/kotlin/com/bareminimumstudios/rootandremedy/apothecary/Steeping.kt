package com.bareminimumstudios.rootandremedy.apothecary

/** Loaded ticks on the heat. The whistle starts a generous window for lifting the lid. */
data class Steeping(val degrees: Int, val ticks: Int) {
    init {
        require(degrees in 60..95 && ticks in 40..600)
    }

    val bitterAt get() = ticks + 100
    fun temperature(elapsed: Int) = minOf(degrees, 20 + elapsed)
    fun progress(elapsed: Int) = (elapsed - (degrees - 20)).coerceAtLeast(0)
    fun ready(elapsed: Int) = progress(elapsed) >= ticks
    fun bitter(elapsed: Int) = progress(elapsed) >= bitterAt
    fun accuracy(elapsed: Int) = if (bitter(elapsed)) 20 else
        (100 - (progress(elapsed) - ticks).coerceAtLeast(0) / 2).coerceAtLeast(50)
}

/** A kettle holds one row of base, flavor and sweetener per serving. Empty extras are optional. */
object KettleIngredients {
    const val COLUMNS = 3
    const val CAPACITY = 3
    const val SLOTS = COLUMNS * CAPACITY

    fun servings(bucket: Boolean) = if (bucket) CAPACITY else 1

    inline fun portions(column: Int, servings: Int, occupied: (Int) -> Boolean): Int {
        var count = 0
        while (count < servings && occupied(column + count * COLUMNS)) count++
        return count
    }

    inline fun incomplete(servings: Int, occupied: (Int) -> Boolean): Int? {
        for (column in 0 until COLUMNS) {
            val present = portions(column, servings, occupied)
            if (present in 1 until servings) return column
        }
        return null
    }
}

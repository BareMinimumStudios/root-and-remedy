package com.bareminimumstudios.rootandremedy.apothecary

/** Coordinates relative to the top left of the hotbar. Slot IDs match the player inventory. */
object StationSlots {
    class Compact {
        private val slots = IntArray(36)
        private var count = 0
        private var columns = 9
        val width get() = columns * 20
        val rise get() = ((count - 1) / columns) * 20

        fun refresh(screenWidth: Int, occupied: (Int) -> Boolean) {
            count = 0
            for (slot in slots.indices) if (slot < 9 || occupied(slot)) slots[count++] = slot
            columns = minOf(count, ((screenWidth - 52) / 20).coerceIn(9, 18))
        }

        fun index(slot: Int): Int {
            for (i in 0 until count) if (slots[i] == slot) return i
            return -1
        }

        fun left(index: Int): Int {
            val rowSize = minOf(columns, count - index / columns * columns)
            return (columns - rowSize) * 10 + index % columns * 20
        }
        fun top(index: Int) = -(index / columns) * 20
        fun hit(x: Double, y: Double): Int {
            if (y < -rise || y >= 20) return -1
            val first = ((y + rise).toInt() / 20 - rise / 20) * -columns
            val offset = x - left(first)
            if (offset < 0 || offset >= columns * 20) return -1
            val index = first + offset.toInt() / 20
            return if (index < count) slots[index] else -1
        }
    }

    fun x(slot: Int) = slot % 9 * 20
    fun y(slot: Int) = if (slot < 9) 0 else (slot / 9 - 4) * 20 - 3

    fun at(x: Double, y: Double, expanded: Boolean): Int {
        if (x < 0 || x >= 180) return -1
        val column = x.toInt() / 20
        if (y >= 0 && y < 20) return column
        if (!expanded || y < -63 || y >= -3) return -1
        return 9 + (y + 63).toInt() / 20 * 9 + column
    }
}

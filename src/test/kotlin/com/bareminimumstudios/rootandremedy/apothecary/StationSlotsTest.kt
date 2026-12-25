package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals

class StationSlotsTest {
    @Test
    fun everyRenderedSlotMapsBackToItsInventoryIndex() {
        for (slot in 0..35) {
            for (edge in listOf(0.0, 19.99)) {
                val x = StationSlots.x(slot) + edge
                val y = StationSlots.y(slot) + edge
                assertEquals(slot, StationSlots.at(x, y, true))
                assertEquals(if (slot < 9) slot else -1, StationSlots.at(x, y, false))
            }
        }
    }

    @Test
    fun compactDrawerKeepsAllOccupiedStacksClickableAtEveryWidth() {
        val drawer = StationSlots.Compact()
        for (width in listOf(320, 360, 480, 640)) for (amount in 0..27) {
            drawer.refresh(width) { it >= 36 - amount }
            for (slot in 0..35) {
                val index = drawer.index(slot)
                if (slot in 9 until 36 - amount) {
                    assertEquals(-1, index)
                    continue
                }
                for (edge in listOf(0.0, 19.99)) {
                    assertEquals(slot, drawer.hit(drawer.left(index) + edge, drawer.top(index) + edge))
                }
            }
            assertEquals(-1, drawer.hit(-1.0, 0.0))
            assertEquals(-1, drawer.hit(drawer.width.toDouble(), 0.0))
        }
    }

    @Test
    fun gapsAndOutsideClicksNeverEquipAnItem() {
        for (y in listOf(-63.1, -3.0, -0.1, 20.0)) assertEquals(-1, StationSlots.at(0.0, y, true))
        for (x in listOf(-0.1, 180.0, 183.0)) assertEquals(-1, StationSlots.at(x, 0.0, true))
    }
}

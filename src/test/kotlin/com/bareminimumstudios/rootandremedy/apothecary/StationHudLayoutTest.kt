package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertTrue

class StationHudLayoutTest {
    @Test
    fun wrappedHeadersLeaveRoomForTheBatchAndLidButtons() {
        for (width in listOf(320, 341, 427, 512, 640, 960)) {
            val layout = StationHudLayout(width, 150, true)
            val y = layout.header(110, 1)
            assertTrue(y - 2 >= 0)
            val previous = layout.headerBottom
            val next = layout.header(width, 2)
            assertTrue(next - 2 > maxOf(24, previous))
            assertTrue(layout.header(85, 1) - 2 > next + 22)
        }
    }

    @Test
    fun helpClearsGaugesFeedbackAndEveryInventoryRow() {
        for (width in listOf(320, 341, 427, 512, 640, 960)) {
            for (height in listOf(240, 270, 288, 360, 480, 720)) {
                for (slots in listOf(9, 10, 18, 27, 36)) {
                    val drawer = StationSlots.Compact()
                    drawer.refresh(width) { it < slots }
                    val top = height - 25 - drawer.rise
                    val layout = StationHudLayout(width, top, false)
                    val panel = minOf(240, width - 100) + 16
                    assertTrue(layout.helpLeft(panel, true, false) >= 78)
                    assertTrue(layout.helpLeft(panel, false, true) + panel <= width - 79)
                    for (lines in 1..3) {
                        assertTrue(layout.helpBottom(lines) < top - 10 * lines - 9)
                    }
                    assertTrue(layout.helpBottom(0) < top)
                    val gauge = layout.gaugeTop((height - 114) / 2, 114)
                    assertTrue(gauge >= 4 && gauge + 114 < top - 32)
                    val expanded = StationHudLayout(width, height - 88, false)
                    assertTrue(expanded.gaugeTop((height - 114) / 2, 114) + 114 < expanded.inventoryTop - 32)
                }
            }
        }
    }
}

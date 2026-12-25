package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OilRulesTest {
    @Test fun dippingConservesCharges() {
        for (charges in 1..4096) for (stack in 1..64) {
            val left = OilRules.remaining(charges, stack)
            assertEquals(charges, minOf(charges, stack) + left)
        }
    }

    @Test fun arrowProfiles() {
        assertEquals(28, OilRules.names.size)
        assertEquals(12, OilRules.arrowPercent.size)
        assertEquals(50, OilRules.duration(100, OilRules.arrowPercent.getValue("poison")))
        assertEquals(100, OilRules.duration(100, OilRules.arrowPercent.getValue("incendiary_arrow")))
        assertEquals(72000, OilRules.duration(72000, 300))
        assertEquals(1, OilRules.duration(1, 1))
    }

    @Test fun strengthRequiresQuality() {
        for (cap in 1..5) {
            val levels = Quality.entries.map { it.amplifier(cap) + 1 }
            assertEquals(cap, levels.last())
            assertEquals(1, levels[Quality.STANDARD.ordinal])
            assertTrue(levels.zipWithNext().all { (low, high) -> low <= high })
            if (cap > 1) assertTrue(levels.dropLast(1).all { it < cap })
        }
        assertEquals(OilRules.names, OilRules.strengths.keys)
        assertEquals(0, Quality.POOR.amplifier(5))
        assertEquals(1, Quality.SUPERIOR.amplifier(3))
        assertEquals(4, Quality.MASTERWORK.amplifier(99))
        assertEquals(0, Quality.MASTERWORK.amplifier(0))
    }

    @Test fun liquidDepth() {
        for (color in listOf(0x884433, 0x24a580, 0x5555d0)) {
            assertEquals(color, Vessel.liquidTone(color, 207))
            assertTrue(Vessel.liquidTone(color, 145) < color)
            assertTrue(Vessel.liquidTone(color, 229) > color)
        }
    }
}

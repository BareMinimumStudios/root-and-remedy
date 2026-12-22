package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VesselTest {
    @Test
    fun `batch tint shades the fill independently of the glass and stopper`() {
        val rose = 0xc65a78
        assertEquals(0xffc65a78.toInt(), Vessel.liquidTint(rose, 0))
        assertEquals(-1, Vessel.liquidTint(rose, -1))
        assertEquals(-1, Vessel.liquidTint(rose, 5))
        for (color in listOf(rose, 0xf6b943, 0x135988, 0x47af53)) {
            val ramp = listOf(2, 1, 0, 3, 4).map { Vessel.liquidTint(color, it) }
            assertTrue(ramp.all { it ushr 24 == 255 })
            for (shift in listOf(0, 8, 16)) {
                val values = ramp.map { it ushr shift and 255 }
                assertTrue(values.zipWithNext().all { (a, b) -> a < b })
            }
        }
    }

    @Test
    fun `all preparations have distinct silhouettes and fit below their spouts`() {
        val products = listOf("honey_jar", "salve", "oil", "tonic", "antidote", "infusion", "tincture", "spirit")
        val shapes = products.map(Vessel::forProduct)
        assertEquals(products.size, shapes.distinct().size)
        assertEquals(products.size, shapes.map { it.profile.toList() }.distinct().size)
        for (shape in shapes) {
            val height = shape.profile[shape.profile.lastIndex - 1]
            // Include the lift while the cover slides into place and the entire exit path.
            for (frame in 0..100) {
                val progress = frame / 100f
                val top = (height + shape.lidHeight + 0.28f) * shape.scale * (1 - progress) + 2 * progress
                assertTrue(shape.nozzle - top >= 1.25f, "$shape at $progress")
            }
        }
    }

    @Test
    fun `each vessel has ascending sections and an open mouth above its fill line`() {
        for (shape in Vessel.entries) {
            val sections = shape.profile.toList().chunked(2)
            assertEquals(0f, sections.first().first())
            assertTrue(sections.all { it.size == 2 && it.last() > 0.23f })
            assertTrue(sections.zipWithNext().all { (a, b) -> a.first() < b.first() })
            assertTrue(shape.capacity > 0.24f && shape.capacity < sections.last().first())
        }
    }
}

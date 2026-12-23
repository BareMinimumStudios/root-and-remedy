package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StationMotionTest {
    @Test
    fun `drying follows each hook and resumes from a saved countdown`() {
        assertEquals(0f, StationMotion.drying(800, 800, 0, 0f))
        assertEquals(0.5f, StationMotion.drying(800, 800, 400, 0f))
        assertEquals(0.25f, StationMotion.drying(2400, 1800, 0, 0f))
        assertEquals(0.5f, StationMotion.drying(2400, 1800, 600, 0f))
        assertEquals(0.75f, StationMotion.drying(2, 1, 0, 0.5f))
        assertEquals(1f, StationMotion.drying(800, 0, 0, 0f))
        assertEquals(1f, StationMotion.drying(800, 12, 99, 0f))
        assertEquals(0f, StationMotion.drying(800, 800, -1, 0f))
        assertEquals(0f, StationMotion.drying(0, 1, 0, 0f))
    }

    @Test
    fun `the lens settles at the same speed across frame rates and releases fully`() {
        fun zoom(fps: Int): Double {
            val lens = FocusMotion()
            repeat(fps / 2) { lens.advance(0.57, 1.0 / fps) }
            val peak = lens.depth
            assertTrue(peak in 0.55..0.57)
            repeat(fps) { lens.advance(0.0, 1.0 / fps) }
            assertEquals(0.0, lens.depth)
            return peak
        }
        assertEquals(zoom(30), zoom(144), 1e-10)
    }

    @Test
    fun `turning away during a zoom releases it without a jump`() {
        val lens = FocusMotion()
        repeat(5) { lens.advance(0.38, 0.016) }
        val start = lens.depth
        assertEquals(start, lens.advance(0.0, 0.0))
        repeat(90) { assertTrue(lens.advance(0.0, 0.016) in 0.0..0.38) }
        assertEquals(0.0, lens.depth)
    }

    @Test
    fun `the pestle crosses zero on the shortest arc and a new stir preserves the pose`() {
        assertEquals(0.0, StationMotion.sweep(7, 1, 0.5))
        assertEquals(2 * PI, StationMotion.sweep(1, 7, 0.5))
        val before = StationMotion.turn(5.0)
        val after = before + StationMotion.turn(0.0)
        assertEquals(cos(before), cos(after), 1e-10)
        assertEquals(sin(before), sin(after), 1e-10)
        assertEquals(0.0, StationMotion.turn(12.0))
    }
}

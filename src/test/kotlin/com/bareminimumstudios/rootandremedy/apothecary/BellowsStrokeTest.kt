package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals

class BellowsStrokeTest {
    @Test
    fun `pressure requires travel from neutral and holding never repeats`() {
        val stroke = BellowsStroke()
        assertEquals(0, stroke.sample(1, 100))
        assertEquals(0, stroke.sample(2, 0))
        assertEquals(0, stroke.sample(2, 100))
        assertEquals(0, stroke.sample(3, 60))
        assertEquals(1, stroke.sample(4, 80))
        assertEquals(0, stroke.sample(10, 100))
        assertEquals(0, stroke.sample(11, -100))
        assertEquals(0, stroke.sample(12, 10))
        assertEquals(-1, stroke.sample(16, -80))
    }

    @Test
    fun `stale or released grabs give no heat`() {
        val stroke = BellowsStroke()
        stroke.sample(3, 0)
        stroke.release()
        assertEquals(0, stroke.sample(7, 90))
        stroke.sample(11, 0)
        assertEquals(0, stroke.sample(50, 90))
    }
}

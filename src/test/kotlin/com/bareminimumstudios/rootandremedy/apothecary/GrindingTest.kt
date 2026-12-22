package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GrindingTest {
    @Test
    fun `either direction works but rocking between two points loses accuracy`() {
        val start = Grinding().stroke(0.12, 0.0).stroke(0.0, -0.12)
        assertEquals(100, start.stroke(-0.12, 0.0).grade(3).second)
        val reversed = start.stroke(0.12, 0.0)
        assertEquals(82, reversed.grade(3).second)
        assertTrue(reversed.stroke(0.0, -0.12).grade(4).second < 82)
    }

    @Test
    fun `rotating by a quarter turn reaches all three targets`() {
        val circle = listOf(0.12 to 0.0, 0.0 to 0.12, -0.12 to 0.0, 0.0 to -0.12)
        var state = Grinding()
        repeat(15) { index ->
            val (x, z) = circle[index % 4]
            state = state.stroke(x, z)
            if (index < 12 && state.turns % 4 == 0) {
                assertEquals((state.turns / 4 - 1) to 100, state.grade(4))
            }
        }
        assertEquals(2 to 0, state.grade(4))
    }

    @Test
    fun `idle clicks and non-finite inputs never advance the mortar`() {
        val first = Grinding().stroke(0.1, 0.0)
        assertEquals(first, first.stroke(0.1, 0.0))
        assertEquals(first, first.stroke(0.0, 0.0))
        assertEquals(first, first.stroke(Double.NaN, 0.0))
        assertEquals(first, first.stroke(2.0, 0.0))
        val mistake = first.stroke(-0.1, 0.0).stroke(0.0, 0.1)
        assertTrue(mistake.grade(3).second < 100)
        assertTrue(mistake.grade(3).second > 0)
    }
}

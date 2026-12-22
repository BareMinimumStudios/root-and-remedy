package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PressureTest {
    @Test
    fun `early late and absent presses miss while the highlighted interval counts`() {
        assertFalse(Pressure.hit(-1, 7))
        for (cue in 0L..7L) {
            val start = cue + Pressure.start(cue)
            val end = start + Pressure.WIDTH
            assertFalse(Pressure.hit(cue, start - 1))
            assertTrue(Pressure.hit(cue, start))
            assertTrue(Pressure.hit(cue, end - 1))
            assertFalse(Pressure.expired(cue, end - 1))
            assertTrue(Pressure.expired(cue, end))
            assertFalse(Pressure.hit(cue, end))
            assertEquals(Pressure.WIDTH, (cue..cue + Pressure.SWEEP).count { Pressure.hit(cue, it) })
        }
    }
}

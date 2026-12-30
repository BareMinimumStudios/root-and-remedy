package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

class StationMotionTest {
    @Test
    fun `cursor stays on the same hook along a stem and either side of each boundary`() {
        val pitch = 33 * PI / 180
        for (slot in 0..3) for (edge in listOf(-0.124, 0.0, 0.124)) {
            val offset = (slot - 1.5) / 4 + edge
            for (up in listOf(0.143, 0.0, -0.18)) {
                val depth = 1.95 - up * sin(pitch) - 0.053 * cos(pitch)
                val y = (0.053 * sin(pitch) - up * cos(pitch)) / depth
                val across = StationMotion.rackOffset(offset / depth, y, 1.95, pitch)
                assertEquals(slot, StationMotion.rackHook(across))
            }
        }
    }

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
    fun `a pitcher stays in frame while pouring and on release`() {
        assertEquals("decant", StationMotion.kettleShot(0.0, 1.0, 1.0, false))
        assertEquals("pitcher", StationMotion.kettleShot(0.0, 1.0, 0.05, false))
        assertEquals("pour", StationMotion.kettleShot(0.0, 0.0, 1.0, false))
        assertEquals(null, StationMotion.kettleShot(0.0, 0.0, 0.0, false))
    }

    @Test
    fun `steady framing takes priority over roasting and serving`() {
        assertEquals("roast", StationMotion.kettleShot(1.0, 0.0, 0.0, false))
        assertEquals("pitcher", StationMotion.kettleShot(1.0, 0.0, 0.0, true))
        assertEquals("pitcher", StationMotion.kettleShot(0.0, 1.0, 1.0, true))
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

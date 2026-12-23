package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TablePourTest {
    @Test
    fun `pitcher clears the tallest glass throughout pickup and return`() {
        for (remaining in 0..2) for (frame in 0..TablePour.TICKS.toInt() * 100) {
            val motion = TablePour(frame / 100f, remaining)
            val angle = motion.angle * PI / 180
            val c = cos(angle)
            val s = sin(angle)
            val right = TablePour.CUP_X + 2
            val top = motion.cupY + 5.45 // includes the cutting
            // One separating axis suffices. The body starts 1.25 pixels behind the spout.
            val separation = maxOf(
                motion.cupZ - 2.0 - 11,
                motion.lipX + 1.25 * TablePour.SCALE * c - right,
                motion.lipY + 1.25 * TablePour.SCALE * s - 12 * TablePour.SCALE * c - top,
                1.25 * TablePour.SCALE + (motion.lipX - right) * c + (motion.lipY - top) * s
            )
            assertTrue(separation > 0.6, "Pitcher body too close at frame $frame")
            assertTrue(motion.cupZ - 2 > 9 || motion.lipY - top > 2, "Spout too close at frame $frame")
        }
    }

    @Test
    fun `the pitcher tips farther for each serving without flipping over`() {
        for (step in 0..80) {
            val age = 7f + step / 10f
            val first = TablePour(age, 2)
            val second = TablePour(age, 1)
            val last = TablePour(age, 0)
            assertTrue(first.angle in 0f..second.angle)
            assertTrue(second.angle < last.angle && last.angle < 90f)
            assertEquals(first.lipX, last.lipX)
            assertEquals(first.lipY, last.lipY)
        }
    }

    @Test
    fun `stream reaches a stationary glass and transfers exactly one serving`() {
        for (remaining in 0..2) {
            val start = TablePour(0f, remaining)
            val end = TablePour(TablePour.TICKS.toFloat(), remaining)
            assertEquals(remaining + 1f, start.portions)
            assertEquals(remaining.toFloat(), end.portions)
            assertEquals(0f, start.fill)
            assertEquals(1f, end.fill)
            for (step in 0..TablePour.TICKS.toInt() * 20) {
                val pour = TablePour(step / 20f, remaining)
                if (pour.flow !in 0f..TablePour.DURATION + TablePour.FLIGHT) continue
                assertEquals(0f, pour.cupY)
                assertEquals(9.75f, pour.cupZ)
                assertEquals(11f, pour.lipY)
                assertEquals(8.5f, pour.potY)
                assertTrue(pour.portions + pour.fill <= remaining + 1.00001f)
            }
        }
    }
}

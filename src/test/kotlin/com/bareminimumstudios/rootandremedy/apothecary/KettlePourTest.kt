package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KettlePourTest {
    @Test
    fun `dragging and automatic pouring clear the full pitcher and its beak`() {
        for (tick in 0..3200) for (grip in 0..10) {
            val pose = KettlePour(tick / 100.0, grip / 10f, pitcher = true)
            val c = cos(pose.angle)
            val s = sin(pose.angle)
            // Conservative bounds of the shared kettle body, handle and angled nozzle.
            fun checkPart(left: Float, low: Float, high: Float, front: Float) {
                val dx = left - KettlePour.SPOUT_X
                val x = pose.lipX + dx * c - ((if (s > 0) high else low) - KettlePour.SPOUT_Y) * s
                val y = pose.lipY + (if (s > 0) dx else 13.25f - KettlePour.SPOUT_X) * s +
                    (low - KettlePour.SPOUT_Y) * c
                val gap = x - pose.targetX
                assertTrue(gap > 4.5f || y > TablePour.HEIGHT + 0.5f)
                assertTrue(gap > 5.75f || y > TablePour.HEIGHT + 0.5f || pose.targetZ - front > 1.5f)
            }
            checkPart(3f, 0f, 8.5f, 13f)
            checkPart(2.75f, 7.25f, 13.5f, 13f)
            checkPart(1.9375f, 3.5f, 6f, 9.5f)
            checkPart(1.48f, 3.4f, 4.3f, 9.5f)
            checkPart(1.03f, 4.25f, 5.85f, 9.5f)
            checkPart(0.48f, 5.75f, 7.9f, 9.5f)
            checkPart(0.03f, 7.1f, 9f, 9.5f)
        }
    }

    @Test
    fun `pitcher slides in and back without restarting on release`() {
        val parked = KettlePour(10.0, 0f, true)
        assertEquals(11.25f, parked.targetZ)
        val start = KettlePour(0.0, 0f, true)
        assertEquals(0f, start.travel)
        assertTrue(start.targetZ > 34f)
        var last = start
        for (step in 1..3200) {
            val age = step / 100.0
            val next = KettlePour(age, 0f, true)
            assertTrue(abs(next.targetZ - last.targetZ) < 0.05f)
            when {
                age < 9 -> assertTrue(next.targetZ <= last.targetZ)
                age <= 23 -> {
                    assertEquals(parked.targetZ, next.targetZ)
                    assertEquals(parked.targetX, next.targetX)
                }
                else -> assertTrue(next.targetZ >= last.targetZ)
            }
            last = next
        }
        assertEquals(start.targetZ, last.targetZ)
        for (step in 0..100) {
            val preview = step / 100.0
            val drag = KettlePour(100.0, 0.8f, true, preview)
            val released = KettlePour(0.0, 0.8f, true, preview)
            assertEquals(drag.targetZ, released.targetZ)
            assertEquals(drag.targetX, released.targetX)
        }
    }

    @Test
    fun `stream passes inside the rim from the first drop to the last`() {
        for (step in 0..1250) {
            val pose = KettlePour(10 + step / 100.0, 0f, pitcher = true)
            assertEquals(1f, pose.lift)
            assertTrue(pose.lipY > TablePour.HEIGHT + 4f)
            // The longest fall is to the empty floor. Solve the stream arc at rim height.
            val drop = (pose.lipY - TablePour.HEIGHT) / (pose.lipY - 1f)
            val time = (sqrt(0.22f * 0.22f + 3.12f * drop) - 0.22f) / 1.56f
            val reach = maxOf(pose.lipX - pose.targetX, pose.targetZ - 8f)
            assertTrue(reach * (1 - time) + 0.32f < TablePour.INNER_RADIUS)
        }
    }
}

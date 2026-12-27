package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.math.cos
import kotlin.math.sin

class GrindingTest {
    @Test
    fun `steady arcs keep full accuracy across holds and every configured grade`() {
        for (count in 2..12) for (speed in listOf(-0.38, 0.23, 0.48)) {
            val path = ToolPath()
            var state = Grinding()
            var last = 0L
            var holdUntil = 0L
            for (tick in 0L..600L) {
                val angle = speed * tick
                val next = path.grind(state, tick, last, cos(angle) * 0.15, sin(angle) * 0.15,
                    tick == 0L, tick < holdUntil)
                if (next == state) continue
                state = next
                last = tick
                if (state.turns % count == 0) holdUntil = tick + 12
                if (state.turns >= count) assertEquals((state.turns / count - 1) to 100, state.grade(count))
                if (state.finished(count)) break
            }
            assertEquals(count * 3, state.turns)
            assertEquals(2 to 100, state.copy(turns = state.turns + 3).grade(count))
        }
    }

    @Test
    fun `only a completed reversal loses direction points`() {
        val start = Grinding(turns = 3, direction = 1)
        assertEquals(100, start.quarterTurn(5, 1).grade(3).second)
        assertEquals(82, start.quarterTurn(5, -1).quarterTurn(3, -1).grade(3).second)
    }

    @Test
    fun `idle clicks and invalid inputs cannot advance a grind`() {
        val path = ToolPath()
        val state = Grinding()
        for ((i, x) in listOf(0.1, 0.1, 0.0, Double.NaN, 2.0).withIndex()) {
            assertEquals(state, path.grind(state, i.toLong(), -10L, x, 0.0, false, false))
        }
    }
}

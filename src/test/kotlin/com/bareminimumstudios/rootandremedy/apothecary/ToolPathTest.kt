package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ToolPathTest {
    @Test
    fun `keyboard laps fit fast and slow recipes with packet rounding and one missed tick`() {
        for (interval in 12..36) for (direction in listOf(-1, 1)) {
            val path = ToolPath()
            val ticks = Pressure.lapTicks(interval, false)
            val laps = (0..interval * 3).filter { tick ->
                val angle = direction * 2 * PI * tick / ticks
                tick != 5 && path.stir(tick.toLong(), round(72 * cos(angle)) / 320,
                    round(72 * sin(angle)) / 320, tick == 0, false)
            }
            assertEquals(listOf(interval, interval * 2, interval * 3), laps)
        }
    }

    @Test
    fun `a continuous loop works in both directions and crosses the angle seam`() {
        for (sign in listOf(1, -1)) for (grinding in listOf(true, false)) {
            val path = ToolPath()
            val turns = (0..32).count {
                val angle = sign * it * PI / 16
                path.sample(it.toLong(), 0.2 * cos(angle), 0.2 * sin(angle), it == 0, grinding)
            }
            assertEquals(if (grinding) 4 else 1, turns)
        }
    }

    @Test
    fun `brisk grinding keeps moving during pressure without overshooting a grade`() {
        for (sign in listOf(-1, 1)) {
            val path = ToolPath()
            var state = Grinding()
            var last = -10L
            for (tick in 0L..30L) {
                val angle = sign * tick * PI / 12
                val updated = path.grind(state, tick, last, 0.15 * cos(angle), 0.15 * sin(angle),
                    start = tick == 0L, pressing = tick in 13L..24L)
                if (updated != state) last = tick
                state = updated
                if (tick in 12L..29L) assertEquals(2, state.turns)
            }
            assertEquals(3, state.turns)
            assertEquals(0, state.error)
            assertEquals(sign, state.direction)
        }
    }

    @Test
    fun holdingThePaddleCannotBankAnotherStir() {
        for (sign in listOf(-1, 1)) {
            val path = ToolPath()
            for (tick in 0L..64L) {
                val angle = sign * tick * PI / 8
                val lap = path.stir(tick, 0.2 * cos(angle), 0.2 * sin(angle), tick == 0L, tick in 17L..48L)
                assertEquals(tick == 16L || tick == 64L, lap)
            }
        }
    }

    @Test
    fun `rapid input retains a quarter stroke but cannot bank repeated credit`() {
        val path = ToolPath()
        val idle = Grinding()
        assertEquals(idle, path.grind(idle, 0, 0, 0.2, 0.0, true, false))
        assertEquals(idle, path.grind(idle, 1, 0, 0.14, 0.14, false, false))
        assertEquals(idle, path.grind(idle, 2, 0, 0.0, 0.2, false, false))
        val first = path.grind(idle, 3, 0, 0.0, 0.2, false, false)
        assertEquals(1, first.turns)
        for (tick in 3L..12L) assertEquals(first, path.grind(first, tick, 3, 0.0, 0.2, false, false))
    }

    @Test
    fun `jitter taps jumps and stale or invalid positions never count`() {
        for (grinding in listOf(true, false)) {
            val path = ToolPath()
            repeat(60) {
                val t = it.toLong()
                assertFalse(path.sample(t, 0.2, if (it % 2 == 0) 0.08 else -0.08, false, grinding))
                assertFalse(path.sample(t, 0.0, 0.2, false, grinding))
            }
            assertFalse(path.sample(80, 0.0, 0.2, false, grinding))
            assertFalse(path.sample(81, 0.0, -0.2, false, grinding))
            assertFalse(path.sample(82, Double.NaN, 0.0, false, grinding))
            assertFalse(path.sample(83, 0.0, 0.0, true, grinding))
        }
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ToolPathTest {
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

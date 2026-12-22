package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DistillationTest {
    private val cut = Distillation(120, 240, 10)
    private val perfect = Result(100, Quality.MASTERWORK)

    @Test
    fun `both cuts count and no cut can undo a burned batch`() {
        assertEquals(perfect, cut.result(110, 250, perfect, Scoring()))
        assertEquals(Result(60, Quality.STANDARD), cut.result(100, 260, perfect, Scoring()))
        val burned = Result(97, Quality.CRUDE)
        assertEquals(burned, cut.result(120, 240, burned, Scoring()))
        assertEquals(Quality.RUINED, cut.result(240, 230, perfect, Scoring()).quality)
        assertEquals(Quality.RUINED, cut.result(120, 400, perfect, Scoring()).quality)
        assertFailsWith<IllegalArgumentException> { Distillation(120, 130, 10) }
    }
}

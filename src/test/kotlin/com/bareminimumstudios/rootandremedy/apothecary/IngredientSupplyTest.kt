package com.bareminimumstudios.rootandremedy.apothecary

import kotlin.test.Test
import kotlin.test.assertEquals

class IngredientSupplyTest {
    @Test fun repeatedAdditionsConsumeSeparatePortions() {
        assertEquals(1, IngredientSupply.mask(intArrayOf(3), 2, 2) { _, _ -> true })
        assertEquals(3, IngredientSupply.mask(intArrayOf(4), 2, 2) { _, _ -> true })
    }

    @Test fun tagsCanYieldToSpecificRequirements() {
        assertEquals(3, IngredientSupply.mask(intArrayOf(1, 1), 1, 2) { step, slot -> step == 0 || slot == 0 })
    }

    @Test fun splitStacksCannotSupplyOneCauldronClick() {
        assertEquals(0, IngredientSupply.mask(intArrayOf(1, 1), 2, 1) { _, _ -> true })
    }

    @Test fun laterAvailableIngredientKeepsItsPosition() {
        assertEquals(4, IngredientSupply.mask(intArrayOf(5), 1, 3) { step, _ -> step == 2 })
    }
}

package com.bareminimumstudios.rootandremedy.compat.viewer

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import dev.emi.emi.api.EmiEntrypoint
import dev.emi.emi.api.EmiPlugin
import dev.emi.emi.api.EmiRegistry
import dev.emi.emi.api.recipe.EmiInfoRecipe
import dev.emi.emi.api.stack.Comparison
import dev.emi.emi.api.stack.EmiStack

@EmiEntrypoint
class RemedyEmiPlugin : EmiPlugin {
    override fun register(registry: EmiRegistry) {
        (Medicine.kinds + TeaBlend.drinkware).forEach { kind ->
            registry.setDefaultComparison(Medicine.item(kind), Comparison.compareData { GuidePayload.subtype(it.itemStack) })
        }
        for (page in GuidePayload.pages) {
            val stack = EmiStack.of(page.stack)
            if (GuidePayload.extra(page.stack)) registry.addEmiStack(stack)
            registry.addRecipe(EmiInfoRecipe(listOf(stack), page.lines, page.id.withPrefix("/")))
        }
    }
}

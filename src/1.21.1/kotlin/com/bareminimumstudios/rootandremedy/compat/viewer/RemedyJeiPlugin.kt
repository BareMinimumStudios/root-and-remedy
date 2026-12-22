package com.bareminimumstudios.rootandremedy.compat.viewer

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.remedyId
import mezz.jei.api.IModPlugin
import mezz.jei.api.JeiPlugin
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter
import mezz.jei.api.ingredients.subtypes.UidContext
import mezz.jei.api.registration.IExtraIngredientRegistration
import mezz.jei.api.registration.IRecipeRegistration
import mezz.jei.api.registration.ISubtypeRegistration
import net.minecraft.world.item.ItemStack

@JeiPlugin
class RemedyJeiPlugin : IModPlugin {
    override fun getPluginUid() = remedyId("jei")

    override fun registerItemSubtypes(registration: ISubtypeRegistration) {
        val interpreter = object : ISubtypeInterpreter<ItemStack> {
            override fun getSubtypeData(stack: ItemStack, context: UidContext) = GuidePayload.subtype(stack)
            @Suppress("OVERRIDE_DEPRECATION") // Required by the JEI 19 subtype interface.
            override fun getLegacyStringSubtypeInfo(stack: ItemStack, context: UidContext) = GuidePayload.subtype(stack)
        }
        Medicine.kinds.forEach { registration.registerSubtypeInterpreter(Medicine.item(it), interpreter) }
    }

    override fun registerExtraIngredients(registration: IExtraIngredientRegistration) {
        registration.addExtraItemStacks(GuidePayload.pages.map { it.stack }.filter { it.item is Medicine })
    }

    override fun registerRecipes(registration: IRecipeRegistration) {
        for (page in GuidePayload.pages) registration.addItemStackInfo(page.stack, *page.lines.toTypedArray())
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.item.ItemStack

object RemedyDescription {
    fun benefit(stack: ItemStack): MutableComponent? {
        val dose = stack.get(RemedyComponents.dose) ?: return null
        val effect = Component.translatable(dose.effect.toLanguageKey("effect"))
        return when {
            (stack.item as? Medicine)?.kind == "antidote" -> Component.translatable("tooltip.rootandremedy.cleanse", effect)
            dose.healing > 0 -> Component.translatable("tooltip.rootandremedy.healing", dose.healing.toString().removeSuffix(".0"))
            dose.duration == 0 -> Component.translatable("tooltip.rootandremedy.instant", effect, dose.amplifier + 1)
            else -> Component.translatable("tooltip.rootandremedy.duration", effect, dose.amplifier + 1,
                (dose.duration / 20f).toString().removeSuffix(".0"))
        }
    }

    fun preview(stack: ItemStack): Component? {
        val grade = stack.get(RemedyComponents.batch)?.quality ?: return null
        val result = benefit(stack) ?: stack.get(RemedyComponents.coating)?.let {
            Component.translatable("tip.rootandremedy.uses", WeaponOils.strength(it), it.charges)
        } ?: return null
        return Component.translatable("tip.rootandremedy.outcome",
            Component.translatable("quality.rootandremedy.${grade.ordinal}"), result)
    }
}

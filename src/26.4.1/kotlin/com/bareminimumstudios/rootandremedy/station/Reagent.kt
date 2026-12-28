package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Distillation
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.Registries
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack

enum class Reagent(val id: String, val potion: String, val color: Int) {
    NETHERWORT("netherwort_tincture", "awkward", 0xa23854),
    LUMINOUS("luminous_tincture", "thick", 0xf4bc38),
    MINERAL("mineral_tincture", "mundane", 0xb94c32);

    val input = TagKey.create(Registries.ITEM, remedyId("distillation/$id"))
    val enabled get() = with(RootAndRemedy.config) {
        when (this@Reagent) {
            NETHERWORT -> netherwortTincture.get()
            LUMINOUS -> luminousTincture.get()
            MINERAL -> mineralTincture.get()
        }
    }

    companion object {
        fun cuts(): Distillation {
            val stage = RootAndRemedy.config.reagentStageSeconds.get() * 20
            return Distillation(stage, stage * 2, RootAndRemedy.config.reagentWindowTicks.get())
        }

        fun output(stack: ItemStack) = entries.firstOrNull { stack.`is`(Medicine.item(it.id)) }
    }
}

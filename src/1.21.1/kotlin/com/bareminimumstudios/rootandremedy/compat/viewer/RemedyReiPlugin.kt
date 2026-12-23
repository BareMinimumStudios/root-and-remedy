package com.bareminimumstudios.rootandremedy.compat.viewer

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import me.shedaniel.rei.api.client.plugins.REIClientPlugin
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry
import me.shedaniel.rei.api.common.entry.comparison.EntryComparator
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry
import me.shedaniel.rei.api.common.util.EntryStacks
import me.shedaniel.rei.plugin.common.displays.DefaultInformationDisplay
import net.minecraft.world.item.ItemStack

open class RemedyReiPlugin : REIClientPlugin {
    override fun registerItemComparators(registry: ItemComparatorRegistry) {
        val comparator = EntryComparator<ItemStack> { _, stack -> GuidePayload.subtype(stack).hashCode().toLong() }
        (Medicine.kinds + TeaBlend.drinkware).forEach { registry.register(comparator, Medicine.item(it)) }
    }

    override fun registerEntries(registry: EntryRegistry) {
        for (page in GuidePayload.pages) {
            if (GuidePayload.extra(page.stack)) registry.addEntry(EntryStacks.of(page.stack))
        }
    }

    override fun registerDisplays(registry: DisplayRegistry) {
        for (page in GuidePayload.pages) {
            registry.add(DefaultInformationDisplay.createFromEntry(EntryStacks.of(page.stack), page.stack.hoverName)
                .lines(page.lines))
        }
    }
}

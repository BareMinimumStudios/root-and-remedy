package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Batch
import com.bareminimumstudios.rootandremedy.apothecary.Infusion
import com.bareminimumstudios.rootandremedy.apothecary.KettleIngredients
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.item.ItemStack

object KettleInfusions {
    private val config get() = RootAndRemedy.config
    private val herbs = Infusion.entries.associateWith {
        TagKey.create(Registries.ITEM, ResourceLocation("c", "herbs/${it.herb}"))
    }

    fun base(id: ResourceLocation?) = if (config.kettleInfusions.get()) Infusion.entries.firstOrNull {
        it.bases.any { name -> id == remedyId(name) }
    } else null

    fun find(id: ResourceLocation?) = if (config.kettleInfusions.get()) Infusion.entries.firstOrNull {
        id == remedyId(it.id)
    } else null

    fun match(id: ResourceLocation?, count: Int, items: List<ItemStack>) = base(id)?.takeIf { tea ->
        count in 1..3 && (0 until count).all { row ->
            val offset = row * KettleIngredients.COLUMNS
            val herb = items[offset + 1]
            accepts(tea, herb) &&
                Medicine.isHoney(items[offset + 2])
        }
    }

    fun accepts(tea: Infusion, herb: ItemStack) =
        herb.`is`(herbs.getValue(tea)) && herb.get(RemedyComponents.dried) == true &&
            IngredientBridge.accepts(herb) && !herb.has(RemedyComponents.ground) && !herb.has(RemedyComponents.batch)

    fun level(tea: Infusion) = config.infusionLevels.get()[tea.id] ?: tea.unlock
    fun window(tea: Infusion) = config.infusionWindows.get()[tea.id] ?: tea.ticks
    fun guide(tea: Infusion) = Component.translatable("book.rootandremedy.${tea.id}", level(tea), window(tea) / 20f)

    fun effect(batch: Batch): MobEffectInstance? {
        if (batch.quality < Quality.REFINED) return null
        val tea = find(batch.recipe) ?: return null
        val type = when (tea) {
            Infusion.CALM -> MobEffects.REGENERATION
            Infusion.STRIDE -> MobEffects.MOVEMENT_SPEED
            Infusion.FOCUS -> MobEffects.DIG_SPEED
        }
        val seconds = config.infusionSeconds.get()[tea.id] ?: tea.seconds
        return MobEffectInstance(type, (seconds * batch.quality.longevity / Quality.REFINED.longevity).toInt() * 20)
    }
}

package com.bareminimumstudios.rootandremedy.herb

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.legacy.*
import com.mojang.serialization.Codec
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.level.levelgen.placement.PlacementContext
import net.minecraft.world.level.levelgen.placement.PlacementFilter
import net.minecraft.world.level.levelgen.placement.PlacementModifierType

class HerbPatchFilter private constructor(private val species: String) : PlacementFilter() {
    override fun shouldPlace(context: PlacementContext, random: RandomSource, pos: BlockPos) =
        RootAndRemedy.config.wildHerbs.get() && Herbs.chance(species) > 0 && !Herbs.usePartner(species)

    override fun type(): PlacementModifierType<*> = TYPE

    companion object {
        private val codec = Codec.STRING.optionalFieldOf("species", "").xmap(::HerbPatchFilter) { it.species }
        val TYPE = PlacementModifierType { codec.codec() }
    }
}

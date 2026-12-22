package com.bareminimumstudios.rootandremedy.herb

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.level.levelgen.placement.PlacementContext
import net.minecraft.world.level.levelgen.placement.PlacementFilter
import net.minecraft.world.level.levelgen.placement.PlacementModifierType

class HerbPatchFilter private constructor() : PlacementFilter() {
    override fun shouldPlace(context: PlacementContext, random: RandomSource, pos: BlockPos) =
        RootAndRemedy.config.wildHerbs.get()

    override fun type(): PlacementModifierType<*> = TYPE

    companion object {
        val TYPE = PlacementModifierType { MapCodec.unit(HerbPatchFilter()) }
    }
}

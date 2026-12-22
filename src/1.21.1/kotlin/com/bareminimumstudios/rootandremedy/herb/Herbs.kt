package com.bareminimumstudios.rootandremedy.herb

import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour

object Herbs {
    val species = listOf(
        "chamomile", "calendula", "lavender", "echinacea", "yarrow", "mint",
        "sage", "thyme", "rosemary", "ginseng", "aloe_vera", "foxglove"
    )

    fun crop() = HerbBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.BEETROOTS))
    fun potProperties(): BlockBehaviour.Properties = BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY)
    fun block(name: String): Block = BuiltInRegistries.BLOCK.get(remedyId(name))
}

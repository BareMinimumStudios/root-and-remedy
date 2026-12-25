package com.bareminimumstudios.rootandremedy.herb

import com.bareminimumstudios.rootandremedy.blockProperties
import com.bareminimumstudios.rootandremedy.CropRates
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.compat.CoffeeBeans
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockBehaviour

object Herbs {
    val species = CropRates.defaults.keys.toList()

    fun chance(name: String) = RootAndRemedy.config.cropGrowth.get()[name] ?: CropRates.defaults[name] ?: 100
    fun plantingItem(name: String) = if (name == "tea_leaf") "tea_cutting" else name
    fun ingredient(name: String) = BuiltInRegistries.ITEM.getValue(remedyId(name))

    // Keep IDs registered for older saves. Only one source supplies wild and creative plants.
    val shared = mapOf("lavender" to "lavender_blossom", "hibiscus" to "hibiscus",
        "tea_leaf" to "green_tea_leaf", "coffee_beans" to "coffee_beans",
        "yerba_mate" to "yerba_mate_leaf", "rooibos" to "rooibos_leaf")
        .mapValues { Identifier.fromNamespaceAndPath("herbalbrews", it.value) }

    fun usePartner(name: String): Boolean {
        if (name == "coffee_beans") return CoffeeBeans.preferredRaw?.let { it != CoffeeBeans.raw } ?: false
        val id = shared[name] ?: return false
        return RootAndRemedy.preferHerbalBrewsPlants && BuiltInRegistries.ITEM.containsKey(id)
    }

    // Random tick acceptance and visible heights in model pixels, from seedling to harvest.
    private val heights = mapOf(
        "chamomile" to listOf(4, 7, 10, 14),
        "calendula" to listOf(4, 7, 10, 14),
        "lavender" to listOf(4, 7, 10, 14),
        "echinacea" to listOf(4, 7, 10, 14),
        "yarrow" to listOf(4, 7, 10, 14),
        "mint" to listOf(3, 5, 6, 8),
        "sage" to listOf(3, 4, 6, 8),
        "thyme" to listOf(3, 4, 5, 6),
        "rosemary" to listOf(4, 5, 7, 9),
        "ginseng" to listOf(4, 7, 10, 14),
        "aloe_vera" to listOf(4, 7, 10, 14),
        "foxglove" to listOf(4, 7, 10, 14),
        "hibiscus" to listOf(4, 7, 8, 11),
        "ginger" to listOf(5, 7, 10, 13),
        "valerian" to listOf(4, 5, 9, 14),
        "nettle" to listOf(3, 6, 9, 12),
        "lemon_balm" to listOf(3, 5, 7, 8),
        "wormwood" to listOf(3, 5, 7, 9),
        "tea_leaf" to listOf(5, 6, 8, 10),
        "coffee_beans" to listOf(4, 6, 9, 11),
        "yerba_mate" to listOf(3, 6, 9, 12),
        "rooibos" to listOf(3, 5, 7, 10)
    )

    fun crop(name: String): HerbBlock {
        val sizes = heights.getValue(name)
        // Later decorations can replace the soil. Recheck survival when the chunk finishes.
        return HerbBlock(blockProperties(name, Blocks.BEETROOTS).postProcess { _, _, pos -> pos }, name, sizes)
    }
    fun potProperties(name: String): BlockBehaviour.Properties = blockProperties("potted_$name", Blocks.POTTED_POPPY)
    fun block(name: String): Block = BuiltInRegistries.BLOCK.getValue(remedyId(name))
}

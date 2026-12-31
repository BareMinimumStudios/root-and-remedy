package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.BrewingMode
import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.herb.Herbs
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.TagKey
import net.minecraft.world.item.ItemStack

enum class TeaLeaf(val drink: String) {
    FRESH(""), GREEN("green_tea"), OOLONG("oolong"), BLACK("black_tea");

    val next get() = entries.getOrNull(ordinal + 1)
}

object IngredientBridge {
    private val excluded = TagKey.create(Registries.ITEM, remedyId("excluded_ingredients"))
    private val leaves = TagKey.create(Registries.ITEM, ResourceLocation("c:herbs/tea_leaf"))
    private val greenTea = ResourceLocation("herbalbrews:green_tea_leaf")
    private val driedTea = ResourceLocation("herbalbrews:dried_green_tea")

    // Herbal Brews uses a distinct green leaf item. Only a rack output carries our dried marker.
    fun rackGreen(stack: ItemStack) = stack.get(RemedyComponents.dried) == true &&
        BuiltInRegistries.ITEM.getKey(stack.item) == driedTea

    fun preparedExample(stack: ItemStack): ItemStack =
        if (BuiltInRegistries.ITEM.getKey(stack.item) == driedTea)
            stack.copy().apply { set(RemedyComponents.dried, true) }
        else stack

    fun accepts(stack: ItemStack): Boolean {
        if (stack.`is`(excluded)) return false
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        if (id == driedTea && !RootAndRemedy.config.sharedPreparedTea.get() && !rackGreen(stack)) return false
        if (id.namespace == MOD_ID || id.namespace == "minecraft") return true
        CoffeeBeans.acceptsPartner(id)?.let { return it }
        return (RootAndRemedy.mode != BrewingMode.STANDALONE && RootAndRemedy.config.sharedIngredients.get()) ||
            Herbs.shared.any { (name, partner) -> id == partner && Herbs.usePartner(name) }
    }

    fun teaLeaf(stack: ItemStack): TeaLeaf? {
        if (stack.isEmpty) return null
        val id = BuiltInRegistries.ITEM.getKey(stack.item)
        return when {
            id == greenTea || stack.`is`(leaves) ->
                if (stack.get(RemedyComponents.dried) == true) TeaLeaf.GREEN else TeaLeaf.FRESH
            id == driedTea -> TeaLeaf.GREEN
            stack.`is`(Medicine.item("oolong_leaves")) -> TeaLeaf.OOLONG
            stack.`is`(Medicine.item("black_tea_leaves")) -> TeaLeaf.BLACK
            else -> null
        }
    }

    fun canDry(stack: ItemStack): Boolean = when (teaLeaf(stack)) {
        TeaLeaf.BLACK -> false
        null -> stack.get(RemedyComponents.dried) != true
        else -> true
    }

    fun dry(stack: ItemStack): ItemStack {
        when (teaLeaf(stack)) {
            TeaLeaf.GREEN -> return ItemStack(Medicine.item("oolong_leaves"))
            TeaLeaf.OOLONG -> return ItemStack(Medicine.item("black_tea_leaves"))
            TeaLeaf.BLACK -> return stack
            else -> Unit
        }
        if (RootAndRemedy.mode.integrated && BuiltInRegistries.ITEM.getKey(stack.item) == greenTea) {
            val dried = BuiltInRegistries.ITEM.getOptional(driedTea).orElse(null)
            if (dried != null) return stack.transmuteCopy(dried).apply { set(RemedyComponents.dried, true) }
        }
        stack.set(RemedyComponents.dried, true)
        return stack
    }
}

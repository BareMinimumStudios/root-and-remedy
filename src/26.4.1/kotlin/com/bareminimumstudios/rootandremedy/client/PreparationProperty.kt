package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.mojang.serialization.Codec
import com.mojang.serialization.MapCodec
import net.minecraft.client.color.item.ItemTintSource
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty
import net.minecraft.world.entity.ItemOwner
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack

object PreparationProperty : RangeSelectItemModelProperty {
    val codec: MapCodec<PreparationProperty> = MapCodec.unit(this)
    override fun type() = codec
    override fun get(stack: ItemStack, level: ClientLevel?, owner: ItemOwner?, seed: Int): Float {
        stack.get(RemedyComponents.batch)?.let { return Garnish.of(it.recipe).predicate }
        val grade = stack.get(RemedyComponents.ground)?.consistency
        val dry = if (stack.get(RemedyComponents.dried) == true) 1f else 0f
        return dry + if (grade == null) 0f else (grade.ordinal + 1) * 2f
    }
}

class LiquidTint(val layer: Int) : ItemTintSource {
    override fun calculate(stack: ItemStack, level: ClientLevel?, owner: LivingEntity?) =
        if (stack.item is Medicine) Medicine.tint(stack, layer) else KettleRenderer.tint(stack, layer)
    override fun type() = codec

    companion object {
        val codec: MapCodec<LiquidTint> = Codec.INT.fieldOf("layer").xmap(::LiquidTint, LiquidTint::layer)
    }
}

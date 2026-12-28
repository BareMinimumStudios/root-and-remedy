package com.bareminimumstudios.rootandremedy.legacy

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.mojang.serialization.Codec
import com.mojang.serialization.DataResult
import com.mojang.serialization.Dynamic
import com.mojang.serialization.JsonOps
import net.minecraft.core.BlockPos
import net.minecraft.nbt.NbtOps
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.phys.AABB

class StackKey<T : Any>(val codec: Codec<T>) {
    val name by lazy { "rootandremedy:" + RemedyComponents.types.entries.first { it.value === this }.key }
}

data class DyedItemColor(val rgb: Int, val tooltip: Boolean) {
    fun rgb() = rgb
}

// Each value has a namespaced key. Preserve other mods' NBT and vanilla stacking.
fun <T : Any> ItemStack.get(key: StackKey<T>): T? {
    val value = tag?.get(key.name) ?: return null
    return key.codec.parse(NbtOps.INSTANCE, value).result().orElse(null)
}
fun <T : Any> ItemStack.getOrDefault(key: StackKey<T>, fallback: T) = get(key) ?: fallback
fun <T : Any> ItemStack.has(key: StackKey<T>) = get(key) != null
fun <T : Any> ItemStack.set(key: StackKey<T>, value: T) {
    val encoded = key.codec.encodeStart(NbtOps.INSTANCE, value).result().orElseThrow()
    orCreateTag.put(key.name, encoded)
}
fun <T : Any> ItemStack.remove(key: StackKey<T>) = removeTagKey(key.name)

fun Player.canInteractWithBlock(pos: BlockPos, extra: Double): Boolean {
    val range = (if (isCreative) 5.0 else 4.5) + extra
    return AABB(pos).distanceToSqr(eyePosition) <= range * range
}

fun Player.blockInteractionRange() = if (isCreative) 5.0 else 4.5
fun Player.canInteractWithEntity(entity: Entity, extra: Double): Boolean {
    val distance = blockInteractionRange() + extra
    return entity.boundingBox.distanceToSqr(eyePosition) <= distance * distance
}
fun MutableComponent.withColor(rgb: Int) = withStyle { it.withColor(rgb) }
fun ItemStack.transmuteCopy(item: Item, count: Int = this.count) = ItemStack(item, count).also { it.tag = tag?.copy() }
fun <T> DataResult<T>.getOrThrow(error: (String) -> Exception): T =
    getOrThrow(false) { throw error(it) }
fun <T> Codec<T>.listOf(min: Int, max: Int) = listOf().comapFlatMap({ values ->
    if (values.size in min..max) DataResult.success(values) else DataResult.error { "Expected $min to $max values" }
}, { it })

val ingredientCodec: Codec<Ingredient> = Codec.PASSTHROUGH.xmap(
    { Ingredient.fromJson(it.convert(JsonOps.INSTANCE).value) },
    { Dynamic(JsonOps.INSTANCE, it.toJson()) }
)

interface LegacyArrow {
    var remedyAmmo: ItemStack
    var remedyWeapon: ItemStack?
}

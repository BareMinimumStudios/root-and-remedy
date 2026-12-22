package com.bareminimumstudios.rootandremedy.compat.viewer

import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.Result
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.HoneyVariety
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import net.minecraft.core.component.DataComponents
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentSerialization
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.DyedItemColor

data class GuidePage(val id: ResourceLocation, val stack: ItemStack, val lines: List<Component>)

/** One-way display data. Clients never submit a recipe, quality score or output. */
class GuidePayload(val first: Boolean, val pages: List<GuidePage>) : CustomPacketPayload {
    override fun type() = TYPE

    private fun write(buffer: RegistryFriendlyByteBuf) {
        buffer.writeBoolean(first)
        buffer.writeCollection(pages) { _, page ->
            buffer.writeResourceLocation(page.id)
            ItemStack.STREAM_CODEC.encode(buffer, page.stack)
            buffer.writeCollection(page.lines) { _, line -> ComponentSerialization.STREAM_CODEC.encode(buffer, line) }
        }
    }

    fun receive() {
        clientPages = if (first) pages else clientPages + pages
    }

    companion object {
        val TYPE = CustomPacketPayload.Type<GuidePayload>(remedyId("guide"))
        val CODEC: StreamCodec<RegistryFriendlyByteBuf, GuidePayload> = CustomPacketPayload.codec(
            GuidePayload::write, ::read
        )
        @Volatile private var clientPages = emptyList<GuidePage>()
        val pages get() = clientPages

        private fun read(buffer: RegistryFriendlyByteBuf): GuidePayload {
            val first = buffer.readBoolean()
            val pages = List(buffer.readVarInt().also { require(it in 0..16) }) {
                val id = buffer.readResourceLocation()
                val stack = ItemStack.STREAM_CODEC.decode(buffer)
                val lines = List(buffer.readVarInt().also { require(it in 0..16) }) {
                    ComponentSerialization.STREAM_CODEC.decode(buffer)
                }
                GuidePage(id, stack, lines)
            }
            return GuidePayload(first, pages)
        }

        fun subtype(stack: ItemStack): String =
            (stack.get(RemedyComponents.batch)?.recipe ?: stack.get(RemedyComponents.honey))?.toString().orEmpty()

        fun create(): List<GuidePayload> {
            val pages = mutableListOf<GuidePage>()
            for (name in PreparationStations.blocks.keys) {
                val item = ItemStack(PreparationStations.block(name))
                pages.add(GuidePage(remedyId("station/$name"), item, listOf(Component.translatable("guide.rootandremedy.$name"))))
            }
            for ((id, honey) in HoneyVariety.varieties) {
                val item = ItemStack(Medicine.item("honey_jar"))
                item.set(RemedyComponents.honey, id)
                item.set(DataComponents.DYED_COLOR, DyedItemColor(honey.color, false))
                val note = Component.translatable("guide.rootandremedy.honey", honey.ticks / 1200,
                    honey.flowers.ifEmpty { "-" }, honey.biome.ifEmpty { "-" }, honey.dominance)
                pages.add(GuidePage(remedyId("honey/${id.namespace}/${id.path}"), item, listOf(note)))
            }
            for ((id, recipe) in BrewRecipe.recipes) {
                val item = recipe.bottle(id, Result(recipe.thresholds[2], Quality.STANDARD), true)
                val lines = mutableListOf<Component>()
                lines.add(Component.translatable("brew.rootandremedy.guide", Medicine.name(id),
                    recipe.mastery, recipe.yield, recipe.maxBatch))
                for (addition in recipe.additions) {
                    val step = addition.step
                    lines.add(Component.translatable("brew.rootandremedy.step", addition.description(),
                        step.temperature, step.interval / 20f, step.ticks / 20f, step.reaction))
                }
                recipe.distillation?.let {
                    lines.add(Component.translatable("guide.rootandremedy.cuts", it.start / 20f, it.end / 20f))
                }
                pages.add(GuidePage(remedyId("brew/${id.namespace}/${id.path}"), item, lines))
            }
            return pages.chunked(16).mapIndexed { index, chunk -> GuidePayload(index == 0, chunk) }
        }
    }
}

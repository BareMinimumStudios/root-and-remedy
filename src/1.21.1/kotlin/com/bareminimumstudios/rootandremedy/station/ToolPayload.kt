package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket
import java.util.WeakHashMap
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer

/** No client-supplied progress, timestamps or scores. */
class ToolPayload(val pos: BlockPos, val x: Int, val z: Int, val action: Int, val recipe: ResourceLocation? = null) : CustomPacketPayload {
    override fun type() = TYPE

    private fun write(buffer: RegistryFriendlyByteBuf) {
        buffer.writeBlockPos(pos)
        buffer.writeByte(x)
        buffer.writeByte(z)
        buffer.writeByte(action)
        if (action == SELECT) buffer.writeResourceLocation(requireNotNull(recipe))
    }

    fun receive(player: ServerPlayer) {
        if (action != START && action != MOVE && action !in BELLOWS..CLOSE_LID) return
        val level = player.serverLevel()
        if (!player.isAlive || player.isSpectator || !player.mayBuild() || !player.canInteractWithBlock(pos, 0.0) ||
            !level.hasChunkAt(pos) || !level.mayInteract(player, pos)) return
        // Leave room for delayed mouse samples and simultaneous bellows input.
        val budget = samples.getOrPut(player) { Samples() }
        if (budget.tick != level.gameTime) {
            budget.tick = level.gameTime
            budget.count = 0
        }
        if (budget.count >= RootAndRemedy.config.toolSamplesPerTick.get()) return
        budget.count++
        val station = level.getBlockEntity(pos) as? StationInventory ?: return
        if (action == CLOSE_LID && station is TeaKettle) {
            station.closeIdle(level, player)
            return
        }
        if (!station.targetedBy(player)) return
        if (action == LID && station is TeaKettle) {
            station.interact(level, player, null, true)
            return
        }
        if (action == BOOK) {
            if (level.gameTime - budget.lastBook in 0L..4L) return
            budget.lastBook = level.gameTime
            val mastery = ApothecaryProgress.get(level.server).level(player.uuid)
            player.connection.send(ClientboundCustomPayloadPacket(GuidePayload.status(player, station, mastery)))
            return
        }
        if (action == TAKE) {
            when (station) {
                is DryingRack -> if (x in 0..3) station.handle(level, player, x, true)
                is Mortar -> station.handle(level, player, true)
                is WoodenHive -> station.interact(level, player, true)
                is TeaKettle -> station.interact(level, player, null)
            }
            return
        }
        if (action == SELECT) {
            if (station is BrewingCauldron && recipe != null) station.select(player, recipe)
            return
        }
        station.moveTool(player, x / 320.0, z / 320.0, action)
    }

    companion object {
        private class Samples(var tick: Long = -1, var count: Int = 0, var lastBook: Long = -10)
        private val samples = WeakHashMap<ServerPlayer, Samples>()

        const val BOOK = 9
        const val LID = 10
        const val CLOSE_LID = 11
        const val TAKE = 8
        const val SELECT = 7
        const val START = 0
        const val MOVE = 1
        const val COOLING = 6
        const val BELLOWS = 3
        const val RELEASE = 4
        const val FUEL = 5
        val TYPE = CustomPacketPayload.Type<ToolPayload>(remedyId("hand_tool"))
        val CODEC: StreamCodec<RegistryFriendlyByteBuf, ToolPayload> = CustomPacketPayload.codec(
            ToolPayload::write, ::read
        )

        private fun read(buffer: RegistryFriendlyByteBuf): ToolPayload {
            val pos = buffer.readBlockPos()
            val x = buffer.readByte().toInt()
            val z = buffer.readByte().toInt()
            val action = buffer.readByte().toInt()
            return ToolPayload(pos, x, z, action, if (action == SELECT) buffer.readResourceLocation() else null)
        }
    }
}

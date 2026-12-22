package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.BlockPos
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.server.level.ServerPlayer

/** No client-supplied progress, timestamps or scores. */
class ToolPayload(val pos: BlockPos, val x: Int, val z: Int, val action: Int) : CustomPacketPayload {
    override fun type() = TYPE

    private fun write(buffer: RegistryFriendlyByteBuf) {
        buffer.writeBlockPos(pos)
        buffer.writeByte(x)
        buffer.writeByte(z)
        buffer.writeByte(action)
    }

    fun receive(player: ServerPlayer) {
        val level = player.serverLevel()
        if (!player.isAlive || player.isSpectator || !player.mayBuild() || !player.canInteractWithBlock(pos, 0.0) ||
            !level.hasChunkAt(pos) || !level.mayInteract(player, pos)) return
        val station = level.getBlockEntity(pos) as? StationInventory ?: return
        if (!station.targetedBy(player)) return
        station.moveTool(player, x / 320.0, z / 320.0, action)
    }

    companion object {
        const val START = 0
        const val MOVE = 1
        const val PRESS = 2
        const val BELLOWS = 3
        const val RELEASE = 4
        const val FUEL = 5
        val TYPE = CustomPacketPayload.Type<ToolPayload>(remedyId("hand_tool"))
        val CODEC: StreamCodec<RegistryFriendlyByteBuf, ToolPayload> = CustomPacketPayload.codec(
            ToolPayload::write, ::read
        )

        private fun read(buffer: RegistryFriendlyByteBuf) = ToolPayload(
            buffer.readBlockPos(), buffer.readByte().toInt(), buffer.readByte().toInt(), buffer.readByte().toInt()
        )
    }
}

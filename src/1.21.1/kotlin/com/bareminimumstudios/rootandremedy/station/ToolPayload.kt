package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import java.util.WeakHashMap
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

/** A hook version only checks for stale clicks. The server owns all timing and scores. */
class ToolPayload(
    val pos: BlockPos, val x: Int, val z: Int, val action: Int,
    val recipe: ResourceLocation? = null, val hookVersion: Long? = null
) {
    fun data() = CompoundTag().apply {
        putByte("action", action.toByte())
        putByte("x", x.toByte())
        putByte("z", z.toByte())
        hookVersion?.let { putLong("hookVersion", it) }
        recipe?.let { putString("recipe", it.toString()) }
    }

    fun receive(player: ServerPlayer) {
        if (action != START && action != MOVE && action !in BELLOWS..HOOK) return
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
        if (!station.visibleInSession(player)) return
        if (action == HOOK) {
            if (station is DryingRack && x in 0..3 && station.hookVersion(x) == hookVersion) {
                station.handle(level, player, x, z != 0)
            }
            return
        }
        if (action == BATCH) {
            if (station is BrewingCauldron) station.interact(level, player, true)
            return
        }
        if (action == USE) {
            if (x !in -100..100 || z !in -100..100) return
            val state = station.blockState
            val top = state.getShape(level, pos).max(Direction.Axis.Y)
            val point = Vec3(pos.x + 0.5 + x / 200.0, pos.y + top, pos.z + 0.5 + z / 200.0)
            (state.block as? Workstation)?.interact(level, pos, player, BlockHitResult(point, Direction.UP, pos, false))
            return
        }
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
        const val TAKE = 8
        const val SELECT = 7
        const val START = 0
        const val MOVE = 1
        const val COOLING = 6
        const val BELLOWS = 3
        const val RELEASE = 4
        const val FUEL = 5
        const val USE = 11
        const val BATCH = 12
        const val HOOK = 13

        fun read(pos: BlockPos, data: CompoundTag): ToolPayload? {
            if (!data.contains("action", 1) || !data.contains("x", 1) || !data.contains("z", 1)) return null
            val action = data.getByte("action").toInt()
            val recipe = if (action == SELECT) ResourceLocation.tryParse(data.getString("recipe")) ?: return null else null
            val hook = if (data.contains("hookVersion", 4)) data.getLong("hookVersion") else null
            return ToolPayload(pos, data.getByte("x").toInt(), data.getByte("z").toInt(), action, recipe, hook)
        }
    }
}

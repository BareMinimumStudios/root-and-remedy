package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.bareminimumstudios.rootandremedy.remedyId
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.station.StationContext
import com.pockyl.diegesis.api.station.StationLogic
import com.pockyl.diegesis.api.station.StationType
import com.pockyl.diegesis.impl.server.StationManager
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.player.Player
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

/** Diegesis owns the session. The block entity remains the single copy of a saved batch. */
object RemedyStations : StationLogic {
    val names = listOf("mortar_and_pestle", "drying_rack", "brewing_cauldron", "alembic") +
        PreparationStations.hives + TeaBlend.kettles

    fun register() {
        for (name in names) {
            Diegesis.station(remedyId(name))
                .block { PreparationStations.block(name) }
                .anchor { level, pos, _ -> PairedStation.anchor(level, pos) }
                .orientation(StationType.Orientation.BLOCK)
                .openWhen { player, pos, _ ->
                    !player.isSpectator && player.mayBuild() && !player.isShiftKeyDown &&
                        player.canInteractWithBlock(pos, 0.0) && player.level().mayInteract(player, pos) &&
                        available(player, pos)
                }
                .leaveWhenHurt()
                .logic { this }
                .register()
        }
    }

    // Check the anchor even when the receiver or upper hive was clicked. Racks reserve per hook.
    private fun available(player: Player, pos: BlockPos): Boolean {
        if (player !is ServerPlayer) return true
        val level = player.serverLevel()
        val entity = level.getBlockEntity(PairedStation.anchor(level, pos)) as? StationInventory ?: return false
        if (!entity.reservedForOther(player, level.gameTime)) return true
        player.displayClientMessage(Component.translatable("station.rootandremedy.busy"), true)
        return false
    }

    // Diegesis checks the block type on its next tick. A same-tick replacement
    // would pass that check and inherit the old station's users.
    internal fun beforeRemoval(level: ServerLevel, pos: BlockPos) {
        val station = Diegesis.activeStation(level, pos).orElse(null) ?: return
        if (station.type().id().namespace != MOD_ID) return
        for (player in station.users().toList()) {
            if (player is ServerPlayer) leave(level, pos, player)
        }
    }

    // Diegesis.close(player) closes every session, including unrelated stations.
    private fun leave(level: ServerLevel, pos: BlockPos, player: ServerPlayer) {
        StationManager.get(level.server).leave(player, pos, true)
    }

    // Players can enter together before the first ingredient reserves the batch.
    // Take a snapshot only on a conflict, since closing a session mutates users().
    override fun tick(station: StationContext) {
        val level = station.level() as? ServerLevel ?: return
        val users = station.users()
        if (users.isEmpty()) return
        val entity = station.blockEntity() as? StationInventory ?: return
        if (entity is DryingRack) return
        val now = level.gameTime
        if (users.none { entity.reservedForOther(it, now) }) return
        for (player in users.toList()) {
            if (player !is ServerPlayer || !entity.reservedForOther(player, now)) continue
            leave(level, station.pos(), player)
            player.displayClientMessage(Component.translatable("station.rootandremedy.busy"), true)
        }
    }

    override fun onOpen(station: StationContext, player: Player) {
        if (player !is ServerPlayer) return
        val entity = station.blockEntity() as? StationInventory ?: return
        // Re-entering a timed step must not count as a cut, addition or collection.
        if (entity is Alembic && entity.active || entity is BrewingCauldron && entity.active) {
            entity.resume(player.serverLevel(), player)
            return
        }
        if (entity is BrewingCauldron && player.mainHandItem.isEmpty) return
        if (entity is TeaKettle && (player.mainHandItem.isEmpty || entity.roast != null || entity.finished)) return
        // The opening click is consumed by Diegesis. Reconstruct the hit on the server once.
        val hit = player.pick(player.blockInteractionRange().coerceAtMost(6.0), 1f, false) as? BlockHitResult ?: return
        val level = player.serverLevel()
        if (hit.type != HitResult.Type.BLOCK || PairedStation.anchor(level, hit.blockPos) != station.pos()) return
        (entity.blockState.block as? Workstation)?.interact(level, hit.blockPos, player, hit)
    }

    override fun onCustomAction(station: StationContext, player: Player, action: String, data: CompoundTag) {
        if (player is ServerPlayer && action == "tool" && player in station.users()) {
            ToolPayload.read(station.pos(), data)?.receive(player)
        }
    }

    override fun onClose(station: StationContext, player: Player) {
        if (player !is ServerPlayer) return
        when (val entity = station.blockEntity()) {
            is Mortar -> entity.releaseTools(player)
            is BrewingCauldron -> entity.releaseTools(player)
            is TeaKettle -> if (!entity.isRemoved && station.blockState().block === entity.blockState.block && station.users().none {
                it !== player && !entity.reservedForOther(it, station.level().gameTime)
            }) entity.closeIdle(player.serverLevel(), player)
        }
    }
}

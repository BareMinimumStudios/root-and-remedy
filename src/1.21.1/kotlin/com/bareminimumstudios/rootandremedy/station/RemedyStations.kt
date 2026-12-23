package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.remedyId
import com.pockyl.diegesis.api.Diegesis
import com.pockyl.diegesis.api.station.StationContext
import com.pockyl.diegesis.api.station.StationLogic
import com.pockyl.diegesis.api.station.StationType
import net.minecraft.nbt.CompoundTag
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
                        player.canInteractWithBlock(pos, 0.0) && player.level().mayInteract(player, pos)
                }
                .leaveWhenHurt()
                .logic { this }
                .register()
        }
    }

    override fun onOpen(station: StationContext, player: Player) {
        if (player !is ServerPlayer) return
        val entity = station.blockEntity() as? StationInventory ?: return
        if (entity is TeaKettle && player.mainHandItem.isEmpty) return
        // The opening click is consumed by Diegesis. Reconstruct the hit on the server once.
        val hit = player.pick(player.blockInteractionRange().coerceAtMost(6.0), 1f, false) as? BlockHitResult ?: return
        val level = player.serverLevel()
        if (hit.type != HitResult.Type.BLOCK || PairedStation.anchor(level, hit.blockPos) != station.pos()) return
        (entity.blockState.block as? Workstation)?.interact(level, hit.blockPos, player, hit)
    }

    override fun onCustomAction(station: StationContext, player: Player, action: String, data: CompoundTag) {
        if (player is ServerPlayer && action == "tool") {
            ToolPayload.read(station.pos(), data)?.receive(player)
        }
    }

    override fun onClose(station: StationContext, player: Player) {
        if (player is ServerPlayer && station.users().none { it !== player }) {
            (station.blockEntity() as? TeaKettle)?.closeIdle(player.serverLevel(), player)
        }
    }
}

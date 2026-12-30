package com.bareminimumstudios.rootandremedy.station

import net.minecraft.core.UUIDUtil
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import java.util.UUID
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player

/** A short, server-side reservation for one batch or one drying hook. */
internal class StationClaim {
    private var owner: UUID? = null
    private var lastUse = 0L

    fun reservedForOther(player: Player, now: Long) = owner != null && owner != player.uuid &&
        now - lastUse in 0L until RootAndRemedy.config.stationReservationSeconds.get() * 20L

    fun busy(player: Player, now: Long): Boolean {
        if (!reservedForOther(player, now)) return false
        player.sendOverlayMessage(Component.translatable("station.rootandremedy.busy"))
        return true
    }

    fun update(player: Player?, now: Long) {
        owner = player?.uuid
        lastUse = now
    }

    fun save(tag: ValueOutput, key: String = "reservation") {
        owner?.let {
            tag.store(key, UUIDUtil.CODEC, it)
            tag.putLong(key + "At", lastUse)
        }
    }

    fun hide(tag: CompoundTag, key: String = "reservation") {
        tag.remove(key)
        tag.remove(key + "At")
    }

    fun load(tag: ValueInput, key: String = "reservation") {
        owner = tag.read(key, UUIDUtil.CODEC).orElse(null)
        lastUse = tag.getLongOr(key + "At", 0L)
    }
}

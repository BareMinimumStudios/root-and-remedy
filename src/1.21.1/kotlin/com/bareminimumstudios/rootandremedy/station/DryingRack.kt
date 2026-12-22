package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class DryingRack(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.rack, pos, state, 4) {
    private val remaining = IntArray(4)

    private val hungAt = LongArray(4) { -100L }
    private val driedAt = LongArray(4) { -100L }

    fun hangingAge(index: Int, now: Long) = (now - hungAt[index]).coerceAtLeast(0)
    fun dryAge(index: Int, now: Long) = (now - driedAt[index]).coerceAtLeast(0)

    override fun renderTag(registries: HolderLookup.Provider) =
        super.renderTag(registries).apply {
            putLongArray("hungAt", hungAt.copyOf())
            putLongArray("driedAt", driedAt.copyOf())
        }

    fun ready(index: Int) = !items[index].isEmpty && remaining[index] == 0

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val held = player.mainHandItem
        val index = ((hit.location.x - blockPos.x) * 4).toInt().coerceIn(0, 3)
        if (!items[index].isEmpty) {
            if (!held.isEmpty || (remaining[index] > 0 && !player.isShiftKeyDown)) {
                player.displayClientMessage(Component.translatable(
                    "rack.rootandremedy.remaining", items[index].hoverName, (remaining[index] + 19) / 20
                ), true)
                return
            }
            take(index, player)
            sound(level, SoundEvents.GRASS_BREAK, 0.34f, 1.2f)
            remaining[index] = 0
        } else {
            val ticks = IngredientProperties.find(held)?.dryTicks ?: 0
            if (ticks == 0 || held.get(RemedyComponents.dried) == true) {
                player.displayClientMessage(Component.translatable("rack.rootandremedy.input"), true)
                return
            }
            items[index] = held.split(1)
            sound(level, SoundEvents.GRASS_PLACE, 0.46f, 0.92f + index * 0.04f)
            hungAt[index] = level.gameTime
            remaining[index] = ticks
        }
        sound(level, SoundEvents.TRIPWIRE_ATTACH, 0.26f, 1.05f)
        publish(level, player)
    }

    override fun tick(level: ServerLevel) {
        var finished = false
        for (i in remaining.indices) {
            if (remaining[i] <= 0 || items[i].isEmpty) continue
            remaining[i]--
            if (remaining[i] == 0) {
                items[i] = IngredientBridge.dry(items[i])
                driedAt[i] = level.gameTime
                finished = true
            } else if (remaining[i] % 20 == 0) saveProgress(level)
        }
        if (finished) {
            sound(level, SoundEvents.AZALEA_LEAVES_HIT, 0.32f, 1.22f)
            publish(level)
        }
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        tag.putIntArray("remaining", remaining)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        tag.getLongArray("hungAt").takeIf { it.size == 4 }?.copyInto(hungAt)
        tag.getLongArray("driedAt").takeIf { it.size == 4 }?.copyInto(driedAt)
        val saved = tag.getIntArray("remaining")
        for (i in remaining.indices) remaining[i] = (saved.getOrNull(i) ?: 0).coerceIn(0, 72000)
    }
}

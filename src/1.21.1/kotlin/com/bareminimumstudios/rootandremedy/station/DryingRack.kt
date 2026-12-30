package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.compat.TeaLeaf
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
    private val claims = Array(4) { StationClaim() }
    private val remaining = IntArray(4)
    private val duration = IntArray(4)
    private var snapshotTime = 0L

    private val hungAt = LongArray(4) { -100L }

    // An old click must never load a newly emptied hook or take its replacement.
    fun hookVersion(index: Int) = if (items[index].isEmpty) Long.MIN_VALUE else hungAt[index]

    fun hangingAge(index: Int, now: Long) = (now - hungAt[index]).coerceAtLeast(0)
    fun drying(index: Int, now: Long, partial: Float) =
        StationMotion.drying(duration[index], remaining[index], now - snapshotTime, partial)

    override fun renderTag(registries: HolderLookup.Provider) =
        super.renderTag(registries).apply {
            claims.forEachIndexed { i, claim -> claim.hide(this, "hook$i") }
            putLong("snapshotTime", level?.gameTime ?: 0L)
            putLongArray("hungAt", hungAt.copyOf())
        }

    internal fun ticksLeft(index: Int) = remaining[index]
    internal fun hookBusy(index: Int, player: Player, now: Long) = claims[index].reservedForOther(player, now)

    fun processing(index: Int) = remaining[index] > 0

    fun ready(index: Int) = !items[index].isEmpty && (!processing(index) ||
        IngredientBridge.teaLeaf(items[index])?.let { it != TeaLeaf.FRESH } == true)

    fun teaHint(index: Int, now: Long): Component? {
        val leaf = IngredientBridge.teaLeaf(items[index]) ?: return null
        val current = if (leaf == TeaLeaf.FRESH) items[index].hoverName
            else Component.translatable("tea.rootandremedy.${leaf.drink}")
        val next = leaf.next ?: return current
        if (!processing(index)) return current
        val left = (remaining[index] - (now - snapshotTime).coerceAtLeast(0)).coerceAtLeast(0)
        return Component.translatable("rack.rootandremedy.tea", current,
            Component.translatable("tea.rootandremedy.${next.drink}"), (left + 19) / 20)
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val right = PairedStation.facing(blockState).counterClockWise
        val offset = hit.location.subtract(blockPos.center)
        val index = ((0.5 + offset.x * right.stepX + offset.z * right.stepZ) * 4).toInt().coerceIn(0, 3)
        handle(level, player, index, player.isShiftKeyDown)
    }

    fun handle(level: ServerLevel, player: Player, index: Int, takeOnly: Boolean) {
        val held = player.mainHandItem
        if (takeOnly && items[index].isEmpty) return
        if (claims[index].busy(player, level.gameTime)) return
        if (!items[index].isEmpty) {
            if (!ready(index) && !takeOnly) {
                player.displayClientMessage(Component.translatable(
                    "rack.rootandremedy.remaining", items[index].hoverName, (remaining[index] + 19) / 20
                ), true)
                return
            }
            if (!take(index, player)) return
            sound(level, SoundEvents.GRASS_BREAK, 0.34f, 1.2f)
            remaining[index] = 0
            duration[index] = 0
        } else {
            val ticks = IngredientProperties.find(held)?.dryTicks ?: 0
            if (ticks == 0 || !IngredientBridge.canDry(held)) {
                player.displayClientMessage(Component.translatable("rack.rootandremedy.input"), true)
                return
            }
            items[index] = held.split(1)
            sound(level, SoundEvents.GRASS_PLACE, 0.46f, 0.92f + index * 0.04f)
            hungAt[index] = level.gameTime
            remaining[index] = ticks
            duration[index] = ticks
        }
        sound(level, SoundEvents.TRIPWIRE_ATTACH, 0.26f, 1.05f)
        claims[index].update(if (items[index].isEmpty) null else player, level.gameTime)
        publish(level, player)
    }

    override fun tick(level: ServerLevel) {
        var finished = false
        for (i in remaining.indices) {
            if (remaining[i] <= 0 || items[i].isEmpty) continue
            remaining[i]--
            if (remaining[i] == 0) {
                // Each finished leaf can be taken immediately or left for the next stage.
                val result = IngredientBridge.dry(items[i])
                items[i] = result
                val stage = IngredientBridge.teaLeaf(result)
                if (stage == TeaLeaf.GREEN || stage == TeaLeaf.OOLONG) {
                    val next = IngredientProperties.find(result)?.dryTicks ?: 0
                    remaining[i] = next
                    duration[i] = next
                }
                finished = true
            } else if (remaining[i] % 20 == 0) saveProgress(level)
        }
        if (finished) {
            sound(level, SoundEvents.BAMBOO_WOOD_BUTTON_CLICK_ON, 0.22f, 1.4f)
            sound(level, SoundEvents.AZALEA_LEAVES_HIT, 0.32f, 1.22f)
            publish(level)
        }
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        claims.forEachIndexed { i, claim -> claim.save(tag, "hook$i") }
        tag.putIntArray("remaining", remaining.copyOf())
        tag.putIntArray("duration", duration.copyOf())
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        claims.forEachIndexed { i, claim -> claim.load(tag, "hook$i") }
        tag.getLongArray("hungAt").takeIf { it.size == 4 }?.copyInto(hungAt)
        val saved = tag.getIntArray("remaining")
        val totals = tag.getIntArray("duration")
        snapshotTime = tag.getLong("snapshotTime")
        for (i in remaining.indices) {
            val left = (saved.getOrNull(i) ?: 0).coerceIn(0, 72000)
            remaining[i] = left
            // Racks saved before the fade only stored the remaining ticks.
            duration[i] = if (left == 0) 0 else
                (totals.getOrNull(i) ?: IngredientProperties.find(items[i])?.dryTicks ?: left).coerceIn(left, 72000)
        }
    }
}

package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.apothecary.Consistency
import com.bareminimumstudios.rootandremedy.apothecary.Grinding
import com.bareminimumstudios.rootandremedy.apothecary.GroundHerb
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import java.util.UUID
import kotlin.math.hypot
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class Mortar(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.mortar, pos, state, 1) {
    var grind = Grinding()
        private set
    var previousSector = -1
        private set
    var lastStroke = -1L
        private set
    private var owner: UUID? = null
    var strokesPerStage = 3
        private set

    private fun preserveGrind() {
        if (grind.turns == 0 || items[0].isEmpty) return
        val (index, accuracy) = grind.grade(strokesPerStage)
        items[0].set(RemedyComponents.ground, GroundHerb(Consistency.entries[index], accuracy))
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val held = player.mainHandItem
        val now = level.gameTime
        if (items[0].isEmpty) {
            val strokes = IngredientProperties.find(held)?.strokes ?: 0
            if (strokes == 0) {
                player.displayClientMessage(Component.translatable("mortar.rootandremedy.input"), true)
                return
            }
            path.reset()
            cue = -1L
            items[0] = held.split(1)
            sound(level, SoundEvents.GRASS_PLACE, 0.4f, 1.1f)
            owner = player.uuid
            grind = Grinding()
            strokesPerStage = strokes
            lastStroke = now
            player.displayClientMessage(Component.translatable("mortar.rootandremedy.begin", strokes), true)
        } else if (owner != player.uuid && now - lastStroke in 0..199) {
            player.displayClientMessage(Component.translatable("station.rootandremedy.busy"), true)
            return
        } else if (player.isShiftKeyDown && held.isEmpty) {
            resolveCue(level, player, false, ::miss)
            preserveGrind()
            take(0, player)
            sound(level, SoundEvents.BUNDLE_INSERT, 0.45f, 1.18f)
            grind = Grinding()
            owner = null
            lastStroke = -1L
        } else {
            player.displayClientMessage(Component.translatable("work.rootandremedy.grind"), true)
            return
        }
        publish(level, player)
    }

    private fun miss() {
        grind = grind.copy(error = (grind.error + 12).coerceAtMost(100))
    }

    override fun moveTool(player: ServerPlayer, x: Double, z: Double, action: Int) {
        val level = player.serverLevel()
        val now = level.gameTime
        if (items[0].isEmpty || owner != player.uuid && now - lastStroke in 0..199) return
        if (action == ToolPayload.PRESS) {
            if (owner == player.uuid) resolveCue(level, player, true, ::miss)
            return
        }
        if (action !in ToolPayload.START..ToolPayload.MOVE) return
        if (!path.sample(now, x, z, action == ToolPayload.START, true) || now - lastStroke < 4) return
        val scale = 0.2 / hypot(x, z)
        val next = grind.stroke(x * scale, z * scale)
        if (next == grind) return
        owner = player.uuid
        grind = next
        lastStroke = now
        advanceCue(level, player, grind.turns % strokesPerStage == 0, ::miss)
        val (stage, accuracy) = grind.grade(strokesPerStage)
        player.displayClientMessage(Component.translatable(
            "mortar.rootandremedy.progress", Component.translatable("grind.rootandremedy.$stage"), accuracy
        ), true)
        sound(level, SoundEvents.TUFF_HIT, 0.58f, 0.8f + stage * 0.12f)
        if (grind.turns % strokesPerStage == 0) sound(level, SoundEvents.GRINDSTONE_USE, 0.22f, 1.36f + stage * 0.14f)
        publish(level, player)
    }

    override fun drop(level: ServerLevel) {
        if (cue >= 0) miss()
        preserveGrind()
        super.drop(level)
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        owner?.let { tag.putUUID("owner", it) }
        tag.putInt("strokes", strokesPerStage)
        tag.putInt("turns", grind.turns)
        tag.putInt("error", grind.error)
        tag.putInt("sector", grind.sector)
        tag.putInt("direction", grind.direction)
        tag.putLong("lastStroke", lastStroke)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        owner = if (tag.hasUUID("owner")) tag.getUUID("owner") else null
        strokesPerStage = tag.getInt("strokes").coerceIn(2, 12)
        if (lastStroke != tag.getLong("lastStroke")) previousSector = grind.sector
        grind = Grinding(tag.getInt("turns").coerceIn(0, 64), tag.getInt("error").coerceIn(0, 100),
            tag.getInt("sector").coerceIn(-1, 7), tag.getInt("direction").coerceIn(-1, 1))
        lastStroke = tag.getLong("lastStroke")
    }
}

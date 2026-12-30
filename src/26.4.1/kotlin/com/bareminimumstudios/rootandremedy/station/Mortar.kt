package com.bareminimumstudios.rootandremedy.station

import net.minecraft.core.UUIDUtil
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Consistency
import com.bareminimumstudios.rootandremedy.apothecary.Grinding
import com.bareminimumstudios.rootandremedy.apothecary.GroundHerb
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.ToolPath
import java.util.UUID
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class Mortar(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.mortar, pos, state, 1) {
    companion object {
        // Original kit units. The bowl, tool, ingredient and camera share this scale.
        const val SCALE = 0.65
    }

    // A quarter turn must come from one hand, even on servers with no reservation.
    private val paths = mutableMapOf<UUID, ToolPath>()

    internal fun releaseTools(player: Player) {
        paths.remove(player.uuid)
        if (owner == player.uuid) releaseGrip()
    }

    var grind = Grinding()
        private set
    var previousSector = -1
        private set
    var lastStroke = -1L
        private set
    private var owner: UUID? = null
    var strokesPerStage = 3
        private set

    internal override fun reservedForOther(player: Player, now: Long) =
        !items[0].isEmpty && owner != null && owner != player.uuid &&
            now - lastStroke in 0L until RootAndRemedy.config.mortarReservationSeconds.get() * 20L

    private fun preserveGrind() {
        if (grind.turns < strokesPerStage || items[0].isEmpty) return
        val (index, accuracy) = grind.grade(strokesPerStage)
        val crushed = when (items[0].item) {
            Items.SUNFLOWER -> "crushed_sunflower"
            Items.PUMPKIN_SEEDS -> "crushed_seeds"
            else -> null
        }
        if (crushed != null && grind.turns >= strokesPerStage && !items[0].has(RemedyComponents.dried)) {
            items[0] = ItemStack(Medicine.item(crushed))
        } else items[0].set(RemedyComponents.ground, GroundHerb(Consistency.entries[index], accuracy))
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        handle(level, player, player.isShiftKeyDown)
    }

    fun handle(level: ServerLevel, player: Player, takeOnly: Boolean) {
        if (takeOnly && items[0].isEmpty) return
        val held = player.mainHandItem
        val now = level.gameTime
        if (items[0].isEmpty) {
            val strokes = IngredientProperties.find(held)?.strokes ?: 0
            if (strokes == 0) {
                player.sendOverlayMessage(Component.translatable("mortar.rootandremedy.input"))
                return
            }
            paths.clear()
            releaseGrip()
            cue = -1L
            items[0] = held.split(1)
            sound(level, SoundEvents.GRASS.placeSound().orElseThrow().value(), 0.4f, 1.1f)
            owner = player.uuid
            grind = Grinding()
            strokesPerStage = strokes
            lastStroke = now
            player.sendOverlayMessage(Component.translatable("mortar.rootandremedy.begin", strokes))
        } else if (reservedForOther(player, now)) {
            player.sendOverlayMessage(Component.translatable("station.rootandremedy.busy"))
            return
        } else if (takeOnly) {
            expireCue(level, ::miss)
            if (cue >= 0) {
                player.sendOverlayMessage(Component.translatable("work.rootandremedy.press_herbs"))
                return
            }
            val original = items[0].copy()
            preserveGrind()
            if (!take(0, player)) {
                items[0] = original
                return
            }
            paths.clear()
            releaseGrip()
            sound(level, SoundEvents.BUNDLE_INSERT, 0.45f, 1.18f)
            grind = Grinding()
            owner = null
            lastStroke = -1L
        } else {
            player.sendOverlayMessage(Component.translatable("work.rootandremedy.grind"))
            return
        }
        publish(level, player)
    }

    override fun tick(level: ServerLevel) {
        if (cue >= 0) expireCue(level, ::miss)
    }

    override fun steady() {
        grind = grind.copy(error = (grind.error - RootAndRemedy.config.grindRecovery.get()).coerceAtLeast(0))
    }

    private fun miss() {
        grind = grind.copy(error = (grind.error + RootAndRemedy.config.pressPenalty.get()).coerceAtMost(100))
    }

    override fun moveTool(player: ServerPlayer, x: Double, z: Double, action: Int) {
        val level = player.level()
        val now = level.gameTime
        if (items[0].isEmpty || reservedForOther(player, now)) return
        if (action !in ToolPayload.START..ToolPayload.MOVE) return
        val pressing = cue >= 0
        if (pressing && owner == player.uuid) checkAim(level, player, x, z, ::miss)
        else if (cue >= 0) advanceCue(level, player, false, ::miss)
        // Let the last hold resolve, then lock Fine even if the mouse keeps moving.
        if (grind.finished(strokesPerStage)) return
        val path = paths.getOrPut(player.uuid) { ToolPath() }
        val next = path.grind(grind, now, lastStroke, x, z, action == ToolPayload.START, pressing)
        if (next == grind) {
            if (!pressing && path.jumped && now - motionAt > 15 && RootAndRemedy.config.practiceFeedback.get()) {
                motion(level, "fast")
                publish(level, player)
            }
            return
        }
        if (next.error > grind.error) motion(level, "reverse")
        owner = player.uuid
        grind = next
        lastStroke = now
        val every = RootAndRemedy.config.mortarPressEvery.get()
        val due = every > 0 && (grind.turns % (strokesPerStage * every) == 0 || grind.finished(strokesPerStage))
        advanceCue(level, player, due, ::miss)
        val stage = grind.grade(strokesPerStage).first
        sound(level, SoundEvents.TUFF.hitSound().orElseThrow().value(), 0.58f, 0.8f + stage * 0.12f)
        if (grind.turns % strokesPerStage == 0) sound(level, SoundEvents.GRINDSTONE_USE, 0.22f, 1.36f + stage * 0.14f)
        publish(level, player)
    }

    override fun drop(level: ServerLevel) {
        if (cue >= 0) miss()
        preserveGrind()
        super.drop(level)
    }

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        owner?.let { tag.store("owner", UUIDUtil.CODEC, it) }
        tag.putInt("strokes", strokesPerStage)
        tag.putInt("turns", grind.turns)
        tag.putInt("error", grind.error)
        tag.putInt("sector", grind.sector)
        tag.putInt("direction", grind.direction)
        tag.putLong("lastStroke", lastStroke)
    }

    override fun loadAdditional(tag: ValueInput) {
        super.loadAdditional(tag)
        owner = tag.read("owner", UUIDUtil.CODEC).orElse(null)
        strokesPerStage = tag.getIntOr("strokes", 0).coerceIn(2, 12)
        if (lastStroke != tag.getLongOr("lastStroke", 0L)) previousSector = grind.sector
        grind = Grinding(tag.getIntOr("turns", 0).coerceIn(0, 64), tag.getIntOr("error", 0).coerceIn(0, 100),
            tag.getIntOr("sector", 0).coerceIn(-1, 7), tag.getIntOr("direction", 0).coerceIn(-1, 1))
        lastStroke = tag.getLongOr("lastStroke", 0L)
    }
}

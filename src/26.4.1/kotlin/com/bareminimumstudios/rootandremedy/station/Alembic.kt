package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.minecraft.util.Prediction
import net.minecraft.core.UUIDUtil
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.bareminimumstudios.rootandremedy.apothecary.Batch
import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Distillation
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.Result
import com.bareminimumstudios.rootandremedy.apothecary.Scoring
import com.bareminimumstudios.rootandremedy.remedyId
import java.util.UUID
import kotlin.math.abs
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderGetter
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class Alembic(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.alembic, pos, state, 1) {
    private var owner: UUID? = null
    private var elapsed = 0
    var cooling = 3
        private set
    var coolingTarget = 2
        private set
    private var coolingError = 0
    private var adjusted = -1L

    override fun moveTool(player: ServerPlayer, x: Double, z: Double, action: Int) {
        val level = player.level()
        if (reagent != null || owner != player.uuid || action != ToolPayload.COOLING || adjusted == level.gameTime) return
        val next = (cooling + x.compareTo(0.0)).coerceIn(1, 5)
        if (next == cooling) return
        adjusted = level.gameTime
        cooling = next
        sound(level, SoundEvents.LEVER_CLICK, 0.22f, 0.68f + cooling * 0.14f)
        publish(level)
    }

    private var syncedAt = 0L
    var target = 0
        private set
    var tolerance = 0
        private set
    var span = 0
        private set

    fun time(now: Long, partial: Float) = elapsed + (now - syncedAt) + partial
    fun collection(now: Long, partial: Float) = ((time(now, partial) - opened) / span.coerceAtLeast(1)).coerceIn(0f, 1f)

    override fun renderTag(registries: HolderGetter.Provider) = super.renderTag(registries).apply {
        val cuts = cuts() ?: return@apply
        putLong("sync", level?.gameTime ?: 0L)
        putInt("target", if (collecting) cuts.end else cuts.start)
        putInt("span", if (collecting) cuts.end - opened else cuts.start)
        putInt("tolerance", cuts.window)
    }

    private var opened = 0
    internal val cutTicksLeft get() = cuts()?.let { ((if (collecting) it.end else it.start) - elapsed).coerceAtLeast(0) }
    val collecting get() = opened > 0
    internal override fun reservedForOther(player: Player, now: Long) = active && owner != player.uuid
    val active get() = owner != null
    val reagent get() = Reagent.output(items[0])
    val color get() = reagent?.color ?: items[0].get(RemedyComponents.batch)?.color
        ?: items[0].get(DataComponents.DYED_COLOR)?.rgb() ?: 0xe2be71

    private fun recipe(stack: ItemStack): BrewRecipe? {
        val batch = stack.get(RemedyComponents.batch) ?: return null
        return BrewRecipe.recipes[batch.recipe]?.takeIf {
            stack.`is`(Medicine.item("infusion")) && it.distillation != null &&
                stack.get(RemedyComponents.infusion) == it.revision && batch.quality != Quality.RUINED
        }
    }

    private fun cuts(): Distillation? {
        reagent?.let { return if (it.enabled) Reagent.cuts() else null }
        val base = if (Medicine.isHoney(items[0])) spiritCuts else recipe(items[0])?.distillation ?: return null
        val grace = RootAndRemedy.config.cutGrace.get()
        return if (grace == 0) base else base.copy(window = (base.window + grace).coerceAtMost(30))
    }

    override fun drop(level: ServerLevel) {
        items[0] = ItemStack.EMPTY
        elapsed = 0
        opened = 0
        cooling = 3
        coolingTarget = 2
        coolingError = 0
        owner = null
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val held = player.mainHandItem
        val progress = ApothecaryProgress.get(level.server)
        if (!active) {
            val reagent = Reagent.entries.firstOrNull { it.enabled && held.`is`(it.input) }
            if (reagent != null) {
                val mastery = RootAndRemedy.config.reagentMastery.get()
                if (progress.level(player.uuid) < mastery) {
                    player.sendOverlayMessage(Component.translatable("alembic.rootandremedy.level", mastery))
                    return
                }
                val water = (0 until 36).map { player.inventory.getItem(it) }.firstOrNull {
                    it !== held && it.`is`(Items.POTION) && it.get(DataComponents.POTION_CONTENTS)?.`is`(Potions.WATER) == true
                }
                if (water == null) {
                    player.sendOverlayMessage(Component.translatable("alembic.rootandremedy.water"))
                    return
                }
                if (!player.isCreative) {
                    if (water.count > 1 && !player.canReceive(ItemStack(Items.GLASS_BOTTLE), 1)) return
                    water.shrink(1)
                    held.shrink(1)
                    player.inventory.placeItemBackInInventory(ItemStack(Items.GLASS_BOTTLE), Prediction.SERVER_ONLY)
                }
                items[0] = ItemStack(Medicine.item(reagent.id))
                owner = player.uuid
                coolingTarget = 3
                sound(level, SoundEvents.BOTTLE_EMPTY, 0.44f, 1.06f)
                publish(level, player)
                return
            }
            val recipe = recipe(held)
            if (!Medicine.isHoney(held) && recipe == null) {
                player.sendOverlayMessage(Component.translatable("alembic.rootandremedy.input"))
                return
            }
            val required = recipe?.mastery ?: RootAndRemedy.config.spiritMastery.get()
            if (progress.level(player.uuid) < required) {
                player.sendOverlayMessage(Component.translatable("alembic.rootandremedy.level", required))
                return
            }
            val empty = StationInputs.honeyReturn(held) ?: ItemStack(Items.GLASS_BOTTLE)
            if (!player.isCreative && !player.canReceive(empty, 1)) return
            items[0] = held.copyWithCount(1)
            if (!player.isCreative) {
                held.shrink(1)
                player.inventory.placeItemBackInInventory(empty, Prediction.SERVER_ONLY)
            }
            owner = player.uuid
            sound(level, SoundEvents.BOTTLE_EMPTY, 0.44f, 1.06f)
            publish(level, player)
            return
        }
        if (owner != player.uuid) {
            player.sendOverlayMessage(Component.translatable("station.rootandremedy.busy"))
            return
        }
        val cuts = cuts() ?: return
        val simple = reagent
        if (simple != null && elapsed < (if (collecting) cuts.end else cuts.start) - cuts.window) return
        if (!collecting && elapsed > 0) {
            motion(level, when {
                simple != null -> "clean_cut"
                elapsed < cuts.start - cuts.window -> "early_cut"
                elapsed > cuts.start + cuts.window -> "late_cut"
                else -> "clean_cut"
            })
            opened = elapsed
            level.playSound(null, blockPos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, 1.1f)
            publish(level, player)
            return
        }
        if (!collecting || !held.`is`(Items.GLASS_BOTTLE)) return
        if (simple != null) {
            val output = ItemStack(Medicine.item(simple.id))
            if (!player.canReceive(output, 1)) return
            startPour(level.gameTime, simple.color, output)
            if (!player.isCreative) held.shrink(1)
            player.inventory.placeItemBackInInventory(output, Prediction.SERVER_ONLY)
            drop(level)
            publish(level, player)
            return
        }
        val recipe = recipe(items[0])
        val source = items[0].get(RemedyComponents.batch)
        val initial = source?.let { Result(it.accuracy, it.quality) } ?: Result(100, Quality.MASTERWORK)
        val controlled = initial.copy(accuracy = (initial.accuracy - cuts.coolingLoss(coolingError)).coerceAtLeast(0))
        val result = cuts.result(opened, elapsed, controlled, recipe?.scoring ?: Scoring())
        var xp = 0
        if (result.quality != Quality.RUINED) {
            val output = if (recipe != null && source != null) {
                recipe.bottle(source.recipe, result, true)
            } else {
                ItemStack(Medicine.item("spirit")).apply {
                    set(RemedyComponents.batch, Batch(remedyId("spirit"), result.quality, result.accuracy, 0xe4deaa))
                }
            }
            if (RootAndRemedy.config.recordMaker.get() && output.has(RemedyComponents.batch)) {
                output.set(RemedyComponents.maker, player.name.string.take(64))
            }
            if (!player.canReceive(output, 1)) return
            if (recipe != null && source != null && !player.isCreative) {
                xp = progress.finish(player.uuid, source.recipe, recipe.mastery, recipe.difficulty, result.quality)
            }
            startPour(level.gameTime, output.get(RemedyComponents.batch)?.color ?: color, output)
            if (!player.isCreative) held.shrink(1)
            player.inventory.placeItemBackInInventory(output, Prediction.SERVER_ONLY)
        }
        if (result.quality == Quality.MASTERWORK) sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, 1.6f)
        if (result.quality == Quality.RUINED) sound(level, SoundEvents.FIRE_EXTINGUISH, 0.4f, 0.85f)
        player.sendOverlayMessage(Component.translatable("brew.rootandremedy.finish",
            Component.translatable("quality.rootandremedy.${result.quality.ordinal}"), result.accuracy, xp, 0))
        drop(level)
        publish(level, player)
    }

    override fun tick(level: ServerLevel) {
        pourSounds(level)
        val id = owner ?: return
        val cuts = cuts()
        if (cuts == null || ++elapsed > cuts.end + 200) {
            level.getPlayerByUUID(id)?.sendSystemMessage(Component.translatable("alembic.rootandremedy.spoiled"))
            sound(level, SoundEvents.FIRE_EXTINGUISH, 0.28f, 1.4f)
            drop(level)
            publish(level)
            return
        }
        val required = if (reagent != null) 3 else cuts.cooling(elapsed)
        if (required != coolingTarget) {
            coolingTarget = required
            sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, if (required > cooling) 1.4f else 0.8f)
            publish(level)
        }
        if (elapsed <= cuts.end) {
            val recovery = RootAndRemedy.config.coolingRecovery.get()
            if (cooling != required) coolingError += abs(cooling - required)
            else if (recovery > 0 && elapsed % recovery == 0 && coolingError > 0) coolingError--
        }
        saveProgress(level)
        if (!collecting && elapsed % 52 == 24) sound(level, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.28f, 0.82f)
        val remaining = (if (collecting) cuts.end else cuts.start) - elapsed
        if (remaining == cuts.window) {
            level.playSound(null, blockPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6f, 1.4f)
        }
        if (elapsed % 4 != 0) return
        val player = level.getPlayerByUUID(id)
        if (player != null && targetedBy(player)) {
            val timing = when {
                reagent != null && remaining <= cuts.window -> Component.translatable("brew.rootandremedy.now")
                abs(remaining) <= cuts.window -> Component.translatable("brew.rootandremedy.now")
                remaining < 0 -> Component.translatable("brew.rootandremedy.late")
                else -> Component.literal("${remaining / 2 / 10f}s")
            }
            val key = if (collecting) "bottle" else "open"
            player.sendOverlayMessage(Component.translatable("alembic.rootandremedy.$key", timing))
        }
        if (elapsed % 12 == 0) {
            val front = PairedStation.facing(blockState)
            val scale = PairedStation.scale(blockState)
            val side = if (PairedStation.expanded(blockState)) 0.19 else 0.32
            level.sendParticles(ParticleTypes.SMOKE, blockPos.x + 0.5 + front.clockWise.stepX * side - front.stepX * 0.11 * scale,
                blockPos.y + 0.63 * scale, blockPos.z + 0.5 + front.clockWise.stepZ * side - front.stepZ * 0.11 * scale,
                1, 0.02, 0.02, 0.02, 0.008)
            if (collecting) level.playSound(null, blockPos, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                SoundSource.BLOCKS, 0.28f, 1.3f)
        }
    }

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        owner?.let { tag.store("owner", UUIDUtil.CODEC, it) }
        tag.putInt("elapsed", elapsed)
        tag.putInt("opened", opened)
        tag.putInt("cooling", cooling)
        tag.putInt("coolingTarget", coolingTarget)
        tag.putInt("coolingError", coolingError)
    }

    override fun loadAdditional(tag: ValueInput) {
        super.loadAdditional(tag)
        owner = tag.read("owner", UUIDUtil.CODEC).orElse(null)
        syncedAt = tag.getLongOr("sync", 0L)
        target = tag.getIntOr("target", 0)
        span = tag.getIntOr("span", 0)
        tolerance = tag.getIntOr("tolerance", 0)
        elapsed = tag.getIntOr("elapsed", 0).coerceIn(0, 2600)
        opened = tag.getIntOr("opened", 0).coerceIn(0, elapsed)
        cooling = if (tag.getInt("cooling").isPresent) tag.getIntOr("cooling", 0).coerceIn(1, 5) else 3
        coolingTarget = tag.getIntOr("coolingTarget", 0).coerceIn(1, 5)
        coolingError = tag.getIntOr("coolingError", 0).coerceIn(0, 9600)
    }

    companion object {
        internal val spiritCuts = Distillation(120, 240, 16)
    }
}

package com.bareminimumstudios.rootandremedy.station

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
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class Alembic(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.alembic, pos, state, 1) {
    private var owner: UUID? = null
    private var elapsed = 0
    private var syncedAt = 0L
    var target = 0
        private set
    var tolerance = 0
        private set
    var span = 0
        private set

    fun time(now: Long, partial: Float) = elapsed + (now - syncedAt) + partial
    fun collection(now: Long, partial: Float) = ((time(now, partial) - opened) / span.coerceAtLeast(1)).coerceIn(0f, 1f)

    override fun renderTag(registries: HolderLookup.Provider) = super.renderTag(registries).apply {
        val cuts = cuts() ?: return@apply
        putLong("sync", level?.gameTime ?: 0L)
        putInt("target", if (collecting) cuts.end else cuts.start)
        putInt("span", if (collecting) cuts.end - opened else cuts.start)
        putInt("tolerance", cuts.window)
    }

    private var opened = 0
    val collecting get() = opened > 0
    val active get() = owner != null
    val color get() = items[0].get(RemedyComponents.batch)?.color
        ?: items[0].get(DataComponents.DYED_COLOR)?.rgb() ?: 0xe2be71

    private fun recipe(stack: ItemStack): BrewRecipe? {
        val batch = stack.get(RemedyComponents.batch) ?: return null
        return BrewRecipe.recipes[batch.recipe]?.takeIf {
            stack.`is`(Medicine.item("infusion")) && it.distillation != null &&
                stack.get(RemedyComponents.infusion) == it.revision && batch.quality != Quality.RUINED
        }
    }

    private fun cuts(): Distillation? = if (Medicine.isHoney(items[0])) spiritCuts
        else recipe(items[0])?.distillation

    override fun drop(level: ServerLevel) {
        items[0] = ItemStack.EMPTY
        elapsed = 0
        opened = 0
        owner = null
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val held = player.mainHandItem
        val progress = ApothecaryProgress.get(level.server)
        if (!active) {
            val recipe = recipe(held)
            if (!Medicine.isHoney(held) && recipe == null) {
                player.displayClientMessage(Component.translatable("alembic.rootandremedy.input"), true)
                return
            }
            val required = recipe?.mastery ?: 15
            if (progress.level(player.uuid) < required) {
                player.displayClientMessage(Component.translatable("alembic.rootandremedy.level", required), true)
                return
            }
            items[0] = held.copyWithCount(1)
            if (!player.isCreative) {
                held.shrink(1)
                player.inventory.placeItemBackInInventory(ItemStack(Items.GLASS_BOTTLE))
            }
            owner = player.uuid
            sound(level, SoundEvents.BOTTLE_EMPTY, 0.44f, 1.06f)
            publish(level, player)
            return
        }
        if (owner != player.uuid) {
            player.displayClientMessage(Component.translatable("station.rootandremedy.busy"), true)
            return
        }
        val cuts = cuts() ?: return
        if (!collecting && held.isEmpty && elapsed > 0) {
            opened = elapsed
            level.playSound(null, blockPos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5f, 1.1f)
            publish(level, player)
            return
        }
        if (!collecting || !held.`is`(Items.GLASS_BOTTLE)) return
        val recipe = recipe(items[0])
        val source = items[0].get(RemedyComponents.batch)
        val initial = source?.let { Result(it.accuracy, it.quality) } ?: Result(100, Quality.MASTERWORK)
        val result = cuts.result(opened, elapsed, initial, recipe?.scoring ?: Scoring())
        var xp = 0
        if (result.quality != Quality.RUINED) {
            val output = if (recipe != null && source != null) {
                xp = progress.finish(player.uuid, source.recipe, recipe.mastery, recipe.difficulty, result.quality)
                recipe.bottle(source.recipe, result, true)
            } else {
                ItemStack(Medicine.item("spirit")).apply {
                    set(RemedyComponents.batch, Batch(remedyId("spirit"), result.quality, result.accuracy, 0xe4deaa))
                }
            }
            startPour(level.gameTime, output.get(RemedyComponents.batch)?.color ?: color, output)
            if (!player.isCreative) held.shrink(1)
            player.inventory.placeItemBackInInventory(output)
        }
        player.displayClientMessage(Component.translatable("brew.rootandremedy.finish",
            Component.translatable("quality.rootandremedy.${result.quality.ordinal}"), result.accuracy, xp, 0), true)
        drop(level)
        publish(level, player)
    }

    override fun tick(level: ServerLevel) {
        pourSounds(level)
        val id = owner ?: return
        val cuts = cuts()
        if (cuts == null || ++elapsed > cuts.end + 200) {
            level.getPlayerByUUID(id)?.displayClientMessage(Component.translatable("alembic.rootandremedy.spoiled"), false)
            sound(level, SoundEvents.FIRE_EXTINGUISH, 0.28f, 1.4f)
            drop(level)
            publish(level)
            return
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
                abs(remaining) <= cuts.window -> Component.translatable("brew.rootandremedy.now")
                remaining < 0 -> Component.translatable("brew.rootandremedy.late")
                else -> Component.literal("${remaining / 2 / 10f}s")
            }
            val key = if (collecting) "bottle" else "open"
            player.displayClientMessage(Component.translatable("alembic.rootandremedy.$key", timing), true)
        }
        if (elapsed % 12 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, blockPos.x + 0.18, blockPos.y + 0.63, blockPos.z + 0.39,
                1, 0.02, 0.02, 0.02, 0.008)
            if (collecting) level.playSound(null, blockPos, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
                SoundSource.BLOCKS, 0.28f, 1.3f)
        }
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        owner?.let { tag.putUUID("owner", it) }
        tag.putInt("elapsed", elapsed)
        tag.putInt("opened", opened)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        owner = if (tag.hasUUID("owner")) tag.getUUID("owner") else null
        syncedAt = tag.getLong("sync")
        target = tag.getInt("target")
        span = tag.getInt("span")
        tolerance = tag.getInt("tolerance")
        elapsed = tag.getInt("elapsed").coerceIn(0, 2600)
        opened = tag.getInt("opened").coerceIn(0, elapsed)
    }

    companion object {
        private val spiritCuts = Distillation(120, 240, 16)
    }
}

package com.bareminimumstudios.rootandremedy.station

import net.minecraft.util.ProblemReporter
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Pollination
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import kotlin.math.abs
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderGetter
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.Mth
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.DyedItemColor
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class WoodenHive(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.hive, pos, state, 1) {
    private val claim = StationClaim()
    internal override fun reservedForOther(player: Player, now: Long) = claim.reservedForOther(player, now)
    private var variety: Identifier? = null
    private var total = 0
    private var remaining = 0
    private var surveyed = false
    private var retry = Pollination.surveyDelay(pos.x, pos.y, pos.z)
    // Packed positions share low bits along farm rows. Spread work sounds and drips independently.
    private val workPhase = Math.floorMod(Mth.getSeed(pos.x, pos.y, pos.z), 400L)
    private var filling = 0
    internal val colony = BeeColony(this)
    private var places = 0
    private var batchCapacity = 1
    private var fallback = 0
    var open = false
        private set
    val hasFlowers get() = places > 0
    val shortOnFlowers get() = places < minOf(residents, batchCapacity)
    val natural get() = RootAndRemedy.config.naturalColonization.get()
    private val workers get() = minOf(residents, places, batchCapacity)
    val capacity get() = RootAndRemedy.config.hiveCapacity.get()
    var residents = 0
        get() = field.coerceAtMost(capacity)
        private set
    var color = 0
        private set
    // Only a completed draw leaves a stain. The next survey can select a different bloom.
    var residueColor: Int? = null
        private set
    private var syncedAt = 0L

    fun progress(now: Long, partial: Float) =
        (1f - (filling - (now - syncedAt) - partial) / 90f).coerceIn(0f, 1f)

    // Keep entity NBT on the server, including names, tags and mod-specific data.
    override fun renderTag(registries: HolderGetter.Provider) = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries).also { tag ->
        super.saveAdditional(tag)
        writeDisplay(tag)
        tag.putLong("syncedAt", level?.gameTime ?: 0L)
    }.buildResult()

    val dispensing get() = filling > 0
    fun estimate(now: Long): Component = when {
        total > 0 && remaining == 0 -> Component.translatable("tip.rootandremedy.ready")
        !open -> Component.translatable("tip.rootandremedy.lane")
        !hasFlowers -> Component.translatable("tip.rootandremedy.short")
        workers == 0 || total == 0 -> Component.translatable("tip.rootandremedy.idle")
        else -> {
            val left = (Pollination.ticksLeft(remaining, workers) - (now - syncedAt).coerceAtLeast(0L)).coerceAtLeast(1L)
            Component.translatable("tip.rootandremedy.eta", (left + 1199) / 1200)
                .apply { if (shortOnFlowers) append(" - ").append(Component.translatable("tip.rootandremedy.short")) }
        }
    }

    internal val honeyReady get() = variety != null && remaining == 0
    val fullness get() = if (total == 0) 0 else 5 - (remaining * 5L + total - 1).div(total).toInt()

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        interact(level, player, false)
    }

    fun interact(level: ServerLevel, player: Player, takeOnly: Boolean) {
        if (takeOnly && items[0].isEmpty) return
        val held = player.mainHandItem
        if (dispensing || claim.busy(player, level.gameTime)) return
        if (held.`is`(Items.GLASS_BOTTLE) && items[0].isEmpty) {
            claim.update(player, level.gameTime)
            items[0] = held.split(1)
            sound(level, SoundEvents.DECORATED_POT.placeSound().orElseThrow().value(), 0.35f, 1.42f)
            publish(level, player)
        } else if (!items[0].isEmpty) {
            if (items[0].has(RemedyComponents.honey) || takeOnly || player.isShiftKeyDown) {
                if (!take(0, player)) return
                claim.update(null, level.gameTime)
                sound(level, SoundEvents.ITEM_PICKUP, 0.28f, 1.15f)
                publish(level, player)
                return
            }
            if (variety != null && remaining == 0) {
                claim.update(player, level.gameTime)
                filling = 90
                sound(level, SoundEvents.LEVER_CLICK, 0.44f, 0.92f)
                publish(level, player)
                return
            }
        }
        val id = variety
        val status = when {
            id != null && remaining == 0 -> Component.translatable("hive.rootandremedy.ready")
            !open -> Component.translatable("hive.rootandremedy.lane")
            !hasFlowers -> Component.translatable("hive.rootandremedy.flowers")
            id == null || workers == 0 -> Component.translatable("hive.rootandremedy.bees")
            else -> Component.translatable("hive.rootandremedy.progress",
                Component.translatableWithFallback(id.toLanguageKey("honey"), id.path), (Pollination.ticksLeft(remaining, workers) + 1199) / 1200)
        }
        player.sendOverlayMessage(status)
    }

    override fun drop(level: ServerLevel) {
        colony.releaseAll(level)
        super.drop(level)
    }

    internal fun arrived(level: ServerLevel) {
        residents = colony.size
        retry = 0
        publish(level)
    }

    private fun updateColony(level: ServerLevel) {
        val wasOpen = open
        val supported = places
        val count = residents
        open = FlightLane.clear(level, blockPos, blockState)
        colony.checkFlights(level)
        if (retry <= 0 || wasOpen != open) {
            retry = RootAndRemedy.config.hiveSurveySeconds.get() * 20
            val bloom = if (open) HoneyVariety.survey(level, blockPos) else null
            places = bloom?.places ?: 0
            colony.survey(level, places, open)
            fallback = if (natural) 0 else places
            val bees = if (natural) colony.size else fallback
            if (variety == null && bloom != null && bees > 0) {
                variety = bloom.id
                batchCapacity = capacity
                total = Pollination.work(bloom.fullTicks, batchCapacity)
                remaining = total
                color = HoneyVariety.varieties.getValue(bloom.id).color
                residents = bees
                publish(level)
                return
            }
            if (count > 0 || colony.size > 0) saveProgress(level)
        }
        residents = if (natural) colony.size else fallback
        if (count != residents || wasOpen != open || supported != places) publish(level)
    }

    override fun tick(level: ServerLevel) {
        // Wait for the assigned phase before the initial lane check. Otherwise an open
        // lane forces the survey early and collapses 64 phases into just 20.
        if (retry <= 0 || surveyed && retry % 20 == 0) {
            updateColony(level)
            surveyed = true
        }
        retry--
        if (dispensing) {
            when (filling) {
                84 -> sound(level, SoundEvents.HONEY_BLOCK_SLIDE, 0.46f, 0.82f)
                76, 53, 31 -> sound(level, SoundEvents.BOTTLE_FILL, 0.28f, 0.69f + (76 - filling) * 0.01f)
                67, 43, 19 -> sound(level, SoundEvents.HONEY_BLOCK.stepSound().orElseThrow().value(), 0.36f, 0.96f)
                7 -> sound(level, SoundEvents.LEVER_CLICK, 0.38f, 1.19f)
            }
            if (--filling == 0) {
                val id = variety ?: return
                if (!items[0].`is`(Items.GLASS_BOTTLE)) return
                items[0] = ItemStack(Medicine.item("honey_jar")).apply {
                    set(RemedyComponents.honey, id)
                    set(DataComponents.DYED_COLOR, DyedItemColor(color))
                }
                residueColor = color
                remaining = 0
                total = 0
                variety = null
                sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.47f, 1.62f)
                val front = PairedStation.facing(blockState)
                val side = front.clockWise
                val scale = PairedStation.scale(blockState)
                val reach = 0.72 * scale
                level.sendParticles(ParticleTypes.WAX_ON, blockPos.x + 0.5 + side.stepX * 0.25 * scale + front.stepX * reach,
                    blockPos.y + 0.38 * scale, blockPos.z + 0.5 + side.stepZ * 0.25 * scale + front.stepZ * reach,
                    1, 0.0, 0.0, 0.0, 0.004)
                publish(level)
            } else saveProgress(level)
            return
        }
        if (remaining == 0 || !open || workers == 0) return
        val before = fullness
        remaining = (remaining - workers).coerceAtLeast(0)
        if (remaining == 0) {
            residueColor = null
            if (RootAndRemedy.config.stationFeedback.get()) sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.35f, 1.55f)
        }
        if (before != fullness) publish(level) else if (retry % 20 == 0) saveProgress(level)
        if (level.gameTime % 400 == workPhase) {
            level.playSound(null, blockPos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS,
                if (RootAndRemedy.config.stationFeedback.get()) 0.12f + 0.2f * workers / capacity.coerceAtLeast(1) else 0.26f,
                0.94f + workPhase / 3400f)
            val rear = PairedStation.facing(blockState).opposite
            val scale = PairedStation.scale(blockState)
            val lift = PairedStation.trunkLift(blockState)
            level.sendParticles(ParticleTypes.FALLING_NECTAR, blockPos.x + 0.5 + rear.stepX * 0.6 * scale,
                blockPos.y + 0.75 * scale + lift / 16, blockPos.z + 0.5 + rear.stepZ * 0.6 * scale,
                1, 0.02 + 0.15 * abs(rear.stepZ), 0.09, 0.02 + 0.15 * abs(rear.stepX), 0.01)
        }
    }

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        claim.save(tag)
        colony.save(tag)
        writeDisplay(tag)
    }

    private fun writeDisplay(tag: ValueOutput) {
        variety?.let { tag.putString("variety", it.toString()) }
        tag.putBoolean("open", open)
        tag.putInt("places", places)
        tag.putInt("batchCapacity", batchCapacity)
        tag.putInt("residents", residents)
        tag.putInt("color", color)
        residueColor?.let { tag.putInt("residueColor", it) }
        tag.putInt("total", total)
        tag.putInt("remaining", remaining)
        tag.putInt("filling", filling)
    }

    override fun loadAdditional(tag: ValueInput) {
        super.loadAdditional(tag)
        variety = Identifier.tryParse(tag.getStringOr("variety", ""))
        color = tag.getIntOr("color", 0)
        residueColor = if (tag.getInt("residueColor").isPresent) tag.getIntOr("residueColor", 0) and 0xffffff else null
        total = tag.getIntOr("total", 0).coerceIn(0, Pollination.MAX_DURATION)
        remaining = tag.getIntOr("remaining", 0).coerceIn(0, total)
        syncedAt = tag.getLongOr("syncedAt", 0L)
        filling = tag.getIntOr("filling", 0).coerceIn(0, 90)
        if (total == 0) variety = null
        batchCapacity = tag.getIntOr("batchCapacity", 0).coerceIn(1, Pollination.MAX_CAPACITY)
        if (tag.getLong("syncedAt").isPresent) {
            residents = tag.getIntOr("residents", 0).coerceIn(0, capacity)
            places = tag.getIntOr("places", 0).coerceIn(0, capacity)
            open = tag.getBooleanOr("open", false)
        } else {
            claim.load(tag)
            colony.load(tag)
            // Old population counters are not entities. Preserve the fill fraction without spawning bees.
            if (!tag.getInt("batchCapacity").isPresent && total > 0) {
                val previous = tag.getIntOr("residents", 0).coerceIn(1, capacity)
                total = (total.toLong() * previous).coerceAtMost(Pollination.MAX_DURATION.toLong()).toInt()
                remaining = (remaining.toLong() * previous).coerceAtMost(total.toLong()).toInt()
                batchCapacity = capacity
            }
            residents = if (natural) colony.size else 0
            places = 0
            open = false
            surveyed = false
            retry = Pollination.surveyDelay(blockPos.x, blockPos.y, blockPos.z)
        }
        if (variety == null || remaining > 0 || !items[0].`is`(Items.GLASS_BOTTLE)) filling = 0
    }
}

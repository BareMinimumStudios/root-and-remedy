package com.bareminimumstudios.rootandremedy.station

import net.minecraft.core.UUIDUtil
import net.minecraft.util.Prediction
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Addition
import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.bareminimumstudios.rootandremedy.apothecary.BellowsStroke
import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Brewing
import com.bareminimumstudios.rootandremedy.apothecary.Mastery
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.ToolPath
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderGetter
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING
import net.minecraft.world.phys.BlockHitResult

class BrewingCauldron(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.cauldron, pos, state, 1) {
    val facing get() = blockState.getValue(HORIZONTAL_FACING)
    private var owner: UUID? = null
    private var lastUse = 0L
    var lastFireChange = -4L
        private set
    var pumped = false
        private set
    var fuel = 0
        private set
    internal val stageTicksLeft get() = BrewRecipe.recipes[selection]?.additions
        ?.getOrNull(brew.stage - 1)?.step?.let { (it.ticks - brew.elapsed).coerceAtLeast(0) }
    internal val limitReason get() = brew.limitReason
    val guideStage get() = brew.stage
    val guideRecipe get() = selection
    val fire get() = brew.fire
    val burning get() = active && fire > 0 && fuel > 0

    companion object {
        const val COAL_TICKS = 1600
        const val CAPACITY = 2 * COAL_TICKS
    }
    private val stroke = BellowsStroke()
    private var fuelSync = 0L

    fun fuelLeft(now: Long) = if (burning) (fuel - (now - fuelSync)).coerceIn(0L, CAPACITY.toLong()).toInt() else fuel

    private var selection: Identifier? = null
    private var revision = 0
    private var sentCondition = -1
    var allowance = 0
        private set
    var stirStyle = ""
        private set
    var qualityLimit = Quality.MASTERWORK.ordinal
    var condition = 100
        private set
    var restUntil = 0L
        private set
    private var practice = 0
    var stirOffset = 0
        private set
    var revolutions = 0
        private set
    private var brew = Brewing(1)
    var bottles = 0
        private set
    var color = 0x356ea8
        private set
    var lastStir = -100L
        private set
    var waterContainer = ItemStack.EMPTY
        private set
    var waterAt = -100L
        private set
    var ingredient = ItemStack.EMPTY
        private set
    var addedAt = -100L
        private set
    var previousStir = -100L
        private set
    var earlierStir = -100L
        private set
    var stageTitle: Component? = null
        private set
    var stirInterval = 0
        private set
    var stepOpens = Long.MAX_VALUE
        private set
    var stepCloses = Long.MAX_VALUE
        private set
    var prepareStep = Long.MAX_VALUE
        private set
    var finalStep = false
        private set
    fun switchTools(now: Long) = now >= prepareStep || stirDue >= prepareStep
    var stirFrom = 0L
        private set
    var stirDue = 0L
        private set
    private var hasWater = false
    val filled get() = owner != null || hasWater
    val active get() = brew.stage > 0 && bottles == 0
    val fill get() = if (bottles > 0) bottles.coerceAtMost(4) else brew.size

    internal override fun reservedForOther(player: Player, now: Long) =
        owner != null && owner != player.uuid &&
            (active || now - lastUse in 0L until RootAndRemedy.config.stationReservationSeconds.get() * 20L)

    private val path = ToolPath()

    internal fun releaseTools(player: Player) {
        if (owner != player.uuid) return
        stroke.release()
        releaseGrip()
        path.reset()
    }

    private fun reset() {
        stroke.release()
        releaseGrip()
        path.reset()
        revolutions = 0
        practice = 0
        if (level?.isClientSide == false) cue = -1L
        owner = null
        hasWater = false
        stageTitle = null
        stirInterval = 0
        waterContainer = ItemStack.EMPTY
        waterAt = -100L
        ingredient = ItemStack.EMPTY
        earlierStir = -100L
        previousStir = -100L
        addedAt = -100L
        selection = null
        revision = 0
        brew = Brewing(1)
        bottles = 0
        items[0] = ItemStack.EMPTY
        color = 0x356ea8
        lastStir = -100L
    }

    // The stored stack is a dose template. Breaking the vessel spills any unbottled liquid.
    override fun drop(level: ServerLevel) = reset()

    private fun hint(player: Player, key: String, vararg args: Any) {
        player.sendOverlayMessage(Component.translatable("brew.rootandremedy.$key", *args))
    }

    override fun steady() = brew.recover()

    private fun miss() {
        val profile = brew.mixing
        if (profile != null) {
            brew.strain(8 + profile.potency / 8)
            return
        }
        brew.cap(if (brew.ceiling > Quality.REFINED) Quality.REFINED else Quality.STANDARD, "skim")
    }

    fun select(player: ServerPlayer, id: Identifier) {
        val level = player.level()
        if (!filled || active || bottles > 0) return hint(player, "water")
        val now = level.gameTime
        if (reservedForOther(player, now))
            return hint(player, "busy")
        val recipe = BrewRecipe.recipes[id] ?: return hint(player, "changed")
        val mastery = ApothecaryProgress.get(level.server).level(player.uuid)
        val limit = minOf(recipe.maxBatch, Mastery.maxBatch(mastery, RootAndRemedy.config.batchInterval.get()))
        if (mastery < recipe.mastery || brew.size > limit) return hint(player, "locked", recipe.mastery, limit)
        selection = id
        reserve(player, now)
        hint(player, "selected", Medicine.name(id), recipe.additions.first().description())
        publish(level, player)
    }

    override fun moveTool(player: ServerPlayer, x: Double, z: Double, action: Int) {
        val level = player.level()
        val now = level.gameTime
        if (!filled || bottles > 0 || reservedForOther(player, now)) return
        // Feeding the fire is separate from adding an ingredient. Incendiary Oil uses coal.
        if (action == ToolPayload.FUEL) {
            val held = player.mainHandItem
            if (!StationInputs.fuel(held)) return hint(player, "fuel")
            if (fuel > CAPACITY - COAL_TICKS) return hint(player, "full")
            if (!player.isCreative) held.shrink(1)
            fuel += COAL_TICKS
            reserve(player, now)
            level.playSound(null, blockPos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.4f, 0.85f)
            hint(player, "fueled", fuel / 20)
            publish(level, player)
            return
        }
        if (!active) return
        if (action == ToolPayload.RELEASE) return stroke.release()
        if (action == ToolPayload.BELLOWS) {
            val change = stroke.sample(now, (x * 320).roundToInt())
            if (change == 0 || now - lastFireChange < 4 || fuel == 0) return
            val up = change > 0
            if (up && fire == 4 || !up && fire == 0) return
            pumped = up
            lastFireChange = now
            brew.adjustFire(up)
            brew.resumeAfterBellows()
            if (up) level.sendParticles(ParticleTypes.SMALL_FLAME, blockPos.x + 0.5 + facing.stepX * 0.49,
                blockPos.y + 0.23, blockPos.z + 0.5 + facing.stepZ * 0.49, 3, 0.055, 0.025, 0.02, 0.012)
            sound(level, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.42f, if (up) 0.82f else 1.16f)
            sound(level, if (up) SoundEvents.FIRECHARGE_USE else SoundEvents.FIRE_EXTINGUISH,
                if (up) 0.25f else 0.14f, if (up) 1.3f else 1.66f)
            publish(level, player)
            return
        }
        if (action !in ToolPayload.START..ToolPayload.MOVE) return
        val recipe = BrewRecipe.recipes[selection] ?: return
        val step = recipe.additions.getOrNull(brew.stage - 1)?.step ?: return
        if (recipe.revision != revision) return
        if ((brew.elapsed < brew.settle(step) || brew.switching(step)) && cue < 0) return
        val pressing = cue >= 0
        if (pressing) checkAim(level, player, x, z, ::miss)
        if (!path.stir(level.gameTime, x, z, action == ToolPayload.START, pressing)) return
        val limit = brew.ceiling
        val offset = brew.sinceStir - brew.interval(step)
        val profile = brew.mixing
        val rushed = brew.remainingRest() > 0
        val lateLap = brew.sinceStir > brew.lateAt(step)
        if (!brew.stir(step)) return
        if (profile != null) motion(level, when {
            rushed -> "rushed"
            lateLap -> "behind"
            else -> "smooth_lap"
        })
        stirOffset = if (profile == null) offset else offset - profile.allowance(step)
        if (brew.ceiling < limit && brew.ceiling == Quality.CRUDE) warn(player, "rushed", brew.ceiling)
        earlierStir = previousStir
        previousStir = lastStir
        lastStir = level.gameTime
        revolutions++
        val frequency = profile?.skimEvery ?: when {
            recipe.difficulty < 20 -> 0
            recipe.difficulty >= 60 -> 2
            else -> 3
        }
        val skim = frequency > 0 && revolutions % frequency == 0
        advanceCue(level, player, skim && brew.canSkim(step, now, pressureGrace), ::miss)
        level.playSound(null, blockPos, SoundEvents.PLAYER_SPLASH, SoundSource.BLOCKS, 0.25f, 1.6f)
        publish(level, player)
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) = interact(level, player, false)

    fun interact(level: ServerLevel, player: Player, batchOnly: Boolean) {
        if (batchOnly && (!filled || active || bottles > 0)) return
        val held = player.mainHandItem
        val now = level.gameTime
        if (!filled) {
            val container = StationInputs.waterReturn(held) ?: return hint(player, "water")
            val visual = ItemStack(held.item)
            if (!player.isCreative && !exchange(player, container)) return
            waterContainer = visual
            waterAt = now
            owner = player.uuid
            lastUse = now
            hint(player, "choose", 1)
            level.playSound(null, blockPos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6f, 1f)
            publish(level, player)
            return
        }
        if (reservedForOther(player, now)) return hint(player, "busy")
        if (!batchOnly && player.isShiftKeyDown && held.isEmpty) {
            reset()
            sound(level, SoundEvents.BUCKET_FILL, 0.42f, 0.94f)
            hint(player, "drain")
            publish(level, player)
            return
        }
        if (bottles > 0) {
            if (now - pourAt in 0..27) return hint(player, "pouring")
            if (!held.`is`(Items.GLASS_BOTTLE)) return hint(player, "bottles", bottles)
            if (!player.canReceive(items[0], 1, 1)) return
            dispense(player)
            publish(level, player)
            return
        }
        val progress = ApothecaryProgress.get(level.server)
        val mastery = progress.level(player.uuid)
        if (!active) {
            val available = BrewRecipe.recipes.filterValues { it.mastery <= mastery }
            val limit = minOf(Mastery.maxBatch(mastery, RootAndRemedy.config.batchInterval.get()), available.values.maxOfOrNull { it.maxBatch } ?: 1)
            if (brew.size > limit) {
                brew = Brewing(1)
                selection = null
                reserve(player, now)
                hint(player, "reset_size", limit)
                publish(level, player)
                return
            }
            if (batchOnly || held.isEmpty) {
                brew = Brewing(brew.size % limit + 1)
                if ((BrewRecipe.recipes[selection]?.maxBatch ?: 0) < brew.size) selection = null
                reserve(player, now)
                hint(player, "choose", brew.size)
                publish(level, player)
                return
            }
            if (held.`is`(Items.BOOK)) {
                val choices = available.filterValues { it.maxBatch >= brew.size }.keys.toList()
                if (choices.isEmpty()) return hint(player, "none")
                val id = choices[(choices.indexOf(selection) + 1) % choices.size]
                reserve(player, now)
                selection = id
                val recipe = BrewRecipe.recipes.getValue(id)
                hint(player, "selected", Medicine.name(id), recipe.additions.first().description())
                publish(level, player)
                return
            }
        }
        val id = selection ?: BrewRecipe.recipes.entries.firstOrNull {
            it.value.mastery <= mastery && it.value.maxBatch >= brew.size && it.value.additions.first().matches(held)
        }?.key ?: return hint(player, "choose", brew.size)
        val recipe = BrewRecipe.recipes[id] ?: return hint(player, "changed")
        if (mastery < recipe.mastery || brew.size > recipe.maxBatch) {
            return hint(player, "locked", recipe.mastery, recipe.maxBatch)
        }
        if (active && (revision != recipe.revision || brew.stage > recipe.additions.size)) return hint(player, "changed")
        val previous = recipe.additions.getOrNull(brew.stage - 1)?.step
        val next = recipe.additions.getOrNull(brew.stage)
        when {
            previous != null && held.isEmpty -> return hint(player, "drag")
            next != null -> {
                if (previous == null && fuel == 0) return hint(player, "fuel")
                val matches = next.matches(held)
                if (!matches || held.count < brew.size) {
                    if (active && !matches && recipe.additions.drop(brew.stage + 1).any { it.matches(held) }) {
                        if (brew.ceiling > Quality.STANDARD) warn(player, "order", Quality.STANDARD)
                        brew.cap(Quality.STANDARD, "order")
                        publish(level, player)
                    }
                    return hint(player, "need", brew.size, next.description())
                }
                if (previous != null && brew.elapsed < previous.ticks / 2) return hint(player, "early")
                val remainder = if (player.isCreative) ItemStack.EMPTY else container(held, next)
                if (!player.canReceive(remainder, brew.size, remainder.count * brew.size)) return
                owner = player.uuid
                selection = id
                revision = recipe.revision
                color = recipe.color
                val previousLimit = brew.ceiling
                ingredient = ItemStack(held.item)
                addedAt = now
                resolveCue(level, player, false, ::miss)
                path.reset()
                if (brew.stage == 0) {
                    practice = mastery
                    brew.mixing = recipe.mixing(mastery)
                }
                add(player, held, next, recipe, remainder)
                if (brew.ceiling < previousLimit) warn(player, brew.limitReason, brew.ceiling)
                level.playSound(null, blockPos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.45f, 1.25f)
            }
            previous != null && (if (recipe.kind == "beeswax") StationInputs.stick(held) else held.`is`(Items.GLASS_BOTTLE)) -> {
                if (brew.elapsed < previous.ticks / 2) return hint(player, "early")
                if (recipe.kind == "beeswax" && !player.canReceive(ItemStack(Medicine.item("beeswax")), amount = recipe.yield * brew.size)) return
                if (brew.ceiling > Quality.CRUDE && brew.underheated(previous)) warn(player, "cold", Quality.CRUDE)
                resolveCue(level, player, false, ::miss)
                val result = brew.finish(previous, recipe.scoring)
                var waitingForSpace = false
                if (result.quality != Quality.RUINED) {
                    val product = recipe.bottle(id, result)
                    if (RootAndRemedy.config.recordMaker.get() && product.has(RemedyComponents.batch)) {
                        product.set(RemedyComponents.maker, player.name.string.take(64))
                    }
                    if (recipe.kind == "beeswax") {
                        player.inventory.placeItemBackInInventory(product.copyWithCount(recipe.yield * brew.size), Prediction.SERVER_ONLY)
                        reset()
                    } else {
                        items[0] = product
                        bottles = recipe.yield * brew.size
                        waitingForSpace = !player.canReceive(product, 1, 1)
                        if (!waitingForSpace) dispense(player)
                    }
                } else reset()
                val xp = if (!player.isCreative && recipe.kind != "pressed_oil" && recipe.kind != "beeswax" && recipe.distillation == null && (recipe.kind != "medicinal_tea" || result.quality >= Quality.REFINED)) {
                    progress.finish(player.uuid, id, recipe.mastery, recipe.difficulty, result.quality)
                } else 0
                if (result.quality == Quality.MASTERWORK) {
                    sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.55f, 1.6f)
                } else if (result.quality == Quality.RUINED) {
                    sound(level, SoundEvents.FIRE_EXTINGUISH, 0.4f, 0.85f)
                }
                if (!waitingForSpace) hint(player, "finish", Component.translatable("quality.rootandremedy.${result.quality.ordinal}"),
                    result.accuracy, xp, bottles)
                lastUse = now
                publish(level, player)
                return
            }
            recipe.kind == "beeswax" -> return hint(player, "wax")
            else -> return hint(player, "bottles", recipe.yield * brew.size)
        }
        lastUse = now
        status(player, recipe)
        publish(level, player)
    }

    private fun reserve(player: Player, now: Long) {
        owner = player.uuid
        lastUse = now
    }

    private fun container(held: ItemStack, next: Addition) = if (next.tea.isNotEmpty()) ItemStack(held.item)
        else if (held.`is`(Medicine.item("pressed_oil")) || held.`is`(Medicine.item("spirit")) || held.`is`(Medicine.item("honey_jar"))) {
            ItemStack(Items.GLASS_BOTTLE)
        } else StationInputs.milkReturn(held) ?: StationInputs.waterReturn(held) ?: StationInputs.honeyReturn(held)
            ?: PreparationStations.remainder(held.copyWithCount(1))

    private fun add(player: Player, held: ItemStack, next: Addition, recipe: BrewRecipe, remainder: ItemStack) {
        val accuracy = held.get(RemedyComponents.ground)?.accuracy
            ?: held.get(RemedyComponents.batch)?.accuracy ?: 100
        val stability = HoneyVariety.varieties[held.get(RemedyComponents.honey)]?.stability ?: 0
        brew.add(next.step, accuracy, recipe.additions.getOrNull(brew.stage - 1)?.step, stability)
        if (player.isCreative) return
        held.shrink(brew.size)
        if (!remainder.isEmpty) repeat(brew.size) { player.inventory.placeItemBackInInventory(remainder.copy(), Prediction.SERVER_ONLY) }
    }

    private fun dispense(player: Player) {
        startPour(player.level().gameTime, color, items[0])
        if (!player.isCreative) player.mainHandItem.shrink(1)
        player.inventory.placeItemBackInInventory(items[0].copyWithCount(1), Prediction.SERVER_ONLY)
        if (--bottles == 0) reset() else reserve(player, player.level().gameTime)
    }

    private fun warn(player: Player, reason: String, limit: Quality) {
        val quality = Component.translatable("quality.rootandremedy.${limit.ordinal}")
        player.sendSystemMessage(Component.translatable("brew.rootandremedy.limit.$reason", quality))
    }

    private fun status(player: Player, recipe: BrewRecipe) {
        val step = recipe.additions[brew.stage - 1].step
        val next = recipe.additions.getOrNull(brew.stage)?.description() ?: if (recipe.kind == "beeswax") Component.translatable("work.rootandremedy.wax") else Items.GLASS_BOTTLE.defaultInstance.hoverName
        val remaining = step.ticks - brew.elapsed
        val timing = when {
            abs(remaining) <= brew.tolerance(step) -> Component.translatable("brew.rootandremedy.now")
            remaining < 0 -> Component.translatable("brew.rootandremedy.late")
            else -> Component.literal("${remaining / 2 / 10f}s")
        }
        val stir = (brew.interval(step) - brew.sinceStir).coerceAtLeast(0)
        // Only the server knows which prepared variants satisfy the active recipe.
        val addition = recipe.additions.getOrNull(brew.stage)
        val tool = if (recipe.kind == "beeswax") Items.STICK else Items.GLASS_BOTTLE
        val slot = (0..35).firstOrNull {
            val stack = player.inventory.getItem(it)
            !stack.isEmpty && if (addition == null) (if (tool == Items.STICK) StationInputs.stick(stack) else stack.`is`(tool))
            else stack.count >= brew.size && addition.matches(stack)
        } ?: -1
        hint(player, "status", if (burning) fire else 0, brew.heat / 10, step.temperature, stir / 2 / 10f, next, timing, slot, brew.stage)
    }

    override fun tick(level: ServerLevel) {
        pourSounds(level)
        if (!active) return
        val recipe = BrewRecipe.recipes[selection]
        val step = recipe?.additions?.getOrNull(brew.stage - 1)?.step
        val previousLimit = brew.ceiling
        if (step != null && recipe.revision == revision) {
            if (brew.heat >= 480 && brew.elapsed % 48 == 19) sound(level, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.27f, 0.83f + fire * 0.11f)
            val hot = burning
            expireCue(level, ::miss)
            brew.tick(step, hot, holding = cue >= 0 || brew.elapsed < brew.settle(step))
            if (brew.mixing != null && RootAndRemedy.config.stationFeedback.get()) {
                if (brew.sinceStir == brew.lateAt(step) && !brew.switching(step)) {
                    sound(level, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.45f, 0.55f)
                }
                if (brew.heat >= (step.temperature + 7) * 10 && brew.elapsed % 32 == 0) {
                    sound(level, SoundEvents.FIRE_EXTINGUISH, 0.16f, 1.6f)
                }
            }
            if (hot) {
                fuel--
                if (fuel == 0) publish(level)
            }
        }
        if (step == null || recipe.revision != revision || brew.expired(step)) {
            sound(level, SoundEvents.FIRE_EXTINGUISH, 0.32f, 1.28f)
            level.getPlayerByUUID(owner!!)?.sendSystemMessage(Component.translatable("brew.rootandremedy.spoiled"))
            reset()
            publish(level)
            return
        }
        if (brew.ceiling < previousLimit) {
            level.getPlayerByUUID(owner!!)?.let { warn(it, brew.limitReason, brew.ceiling) }
            publish(level)
        }
        saveProgress(level)
        if (brew.elapsed == step.ticks - brew.tolerance(step)) {
            level.playSound(null, blockPos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6f, 1.25f)
        }
        if (brew.elapsed % 4 != 0) return
        val player = level.getPlayerByUUID(owner!!)
        if (player != null && targetedBy(player)) {
            status(player, recipe)
            if (brew.mixing != null && brew.elapsed % 12 == 0 && abs(brew.condition(step) - sentCondition) >= 5) {
                publish(level)
            }
        }
        val bubbling = RootAndRemedy.config.stationFeedback.get() && brew.mixing != null
        val excess = brew.heat / 10 - step.temperature
        val period = if (!bubbling) 8 else if (excess > 5) 4 else if (excess < -5) 16 else 8
        if (brew.heat >= 450 && brew.elapsed % period == 0) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, blockPos.x + 0.5, blockPos.y + 0.88, blockPos.z + 0.5,
                if (bubbling && excess > 5) 4 else 2, 0.16, 0.02, 0.16, 0.012)
            if (brew.heat >= 700) level.sendParticles(ParticleTypes.CLOUD, blockPos.x + 0.5, blockPos.y + 0.94,
                blockPos.z + 0.5, 1, 0.08, 0.01, 0.08, 0.018)
        }
    }

    // Only the item type is needed for the animation. Never send the dose template or scoring history.
    override fun renderTag(registries: HolderGetter.Provider) = CompoundTag().apply {
        putInt("fuel", fuel)
        putInt("fire", fire)
        putLong("lastFireChange", lastFireChange)
        putBoolean("pumped", pumped)
        putLong("fuelSync", level?.gameTime ?: 0L)
        putBoolean("filled", filled)
        putInt("waterItem", BuiltInRegistries.ITEM.getId(waterContainer.item))
        putLong("waterAt", waterAt)
        selection?.let { putString("recipe", it.toString()) }
        putInt("bottles", bottles)
        putInt("size", fill)
        putInt("color", color)
        putBoolean("active", active)
        putInt("stirOffset", stirOffset)
        putInt("revolutions", revolutions)
        if (active) {
            val recipe = BrewRecipe.recipes[selection]
            val step = recipe?.additions?.getOrNull(brew.stage - 1)?.step
            if (step != null) {
                putInt("qualityLimit", brew.ceiling.ordinal)
                putString("limitReason", brew.limitReason)
                putInt("stage", brew.stage)
                putInt("steps", recipe.additions.size)
                brew.mixing?.let {
                    putString("stirStyle", it.style(step))
                    sentCondition = brew.condition(step)
                    putInt("condition", sentCondition)
                    putLong("restUntil", (level?.gameTime ?: 0L) + brew.remainingRest())
                    putInt("allowance", it.allowance(step) + brew.restCredit)
                }
                putInt("interval", brew.interval(step))
                val deadline = (level?.gameTime ?: 0L) + step.ticks - brew.elapsed
                putBoolean("finalStep", brew.stage == recipe.additions.size)
                putLong("prepareStep", deadline - step.ticks + brew.prepareAt(step))
                putLong("stepOpens", deadline - brew.tolerance(step))
                putLong("stepCloses", deadline + brew.tolerance(step))
                val stirStart = deadline - step.ticks + brew.settle(step)
                putLong("stirFrom", stirStart)
                putLong("due", maxOf(stirStart, level?.gameTime ?: 0L) + brew.interval(step) - brew.sinceStir)
            }
            putInt("ingredient", BuiltInRegistries.ITEM.getId(ingredient.item))
            putLong("addedAt", addedAt)
            putLong("lastStir", lastStir)
            putLong("previousStir", previousStir)
            putLong("earlierStir", earlierStir)
        }
    }

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        owner?.let { tag.store("owner", UUIDUtil.CODEC, it) }
        selection?.let { tag.putString("recipe", it.toString()) }
        tag.putLong("lastUse", lastUse)
        tag.putLong("lastStir", lastStir)
        tag.putInt("revolutions", revolutions)
        tag.putInt("revision", revision)
        tag.putInt("color", color)
        tag.putInt("fuel", fuel)
        tag.putInt("bottles", bottles)
        tag.putInt("size", brew.size)
        tag.putInt("ceiling", brew.ceiling.ordinal)
        tag.putString("limitReason", brew.limitReason)
        tag.putInt("stage", brew.stage)
        tag.putInt("elapsed", brew.elapsed)
        tag.putInt("samples", brew.samples)
        tag.putInt("heat", brew.heat)
        tag.putInt("flame", brew.flame)
        tag.putInt("fire", brew.fire)
        tag.putInt("peakHeat", brew.peakHeat)
        tag.putInt("practice", practice)
        tag.putInt("restCredit", brew.restCredit)
        tag.putInt("strain", brew.strain)
        tag.putInt("rushed", brew.rushed)
        tag.putInt("bellowsAllowance", brew.bellowsAllowance)
        tag.putInt("sinceStir", brew.sinceStir)
        tag.putInt("preparation", brew.preparation)
        tag.putInt("temperature", brew.temperature)
        tag.putInt("stirring", brew.stirring)
        tag.putInt("timing", brew.timing)
    }

    override fun loadAdditional(tag: ValueInput) {
        super.loadAdditional(tag)
        fuel = tag.getIntOr("fuel", 0).coerceIn(0, CAPACITY)
        if (tag.getInt("filled").isPresent && level?.isClientSide != false) {
            reset()
            stirStyle = tag.getStringOr("stirStyle", "")
            qualityLimit = tag.getIntOr("qualityLimit", Quality.MASTERWORK.ordinal)
            condition = tag.getIntOr("condition", 0)
            restUntil = tag.getLongOr("restUntil", 0L)
            stirOffset = tag.getIntOr("stirOffset", 0)
            revolutions = tag.getIntOr("revolutions", 0)
            selection = tag.getStringOr("recipe", "").takeIf { it.isNotEmpty() }?.let(Identifier::tryParse)
            waterContainer = ItemStack(BuiltInRegistries.ITEM.byId(tag.getIntOr("waterItem", 0)))
            waterAt = tag.getLongOr("waterAt", -100L)
            hasWater = tag.getBooleanOr("filled", false)
            bottles = tag.getIntOr("bottles", 0).coerceIn(0, 16)
            color = tag.getIntOr("color", 0)
            brew = Brewing(tag.getIntOr("size", 0).coerceIn(1, 4))
            brew.fire = tag.getIntOr("fire", 0).coerceIn(0, 4)
            lastFireChange = tag.getLongOr("lastFireChange", 0L)
            pumped = tag.getBooleanOr("pumped", false)
            fuelSync = tag.getLongOr("fuelSync", 0L)
            if (tag.getBooleanOr("active", false)) {
                brew.limitReason = tag.getStringOr("limitReason", "")
                brew.stage = tag.getIntOr("stage", 0).coerceIn(1, 12)
                stirInterval = tag.getIntOr("interval", 0)
                finalStep = tag.getBooleanOr("finalStep", false)
                prepareStep = tag.getLongOr("prepareStep", Long.MAX_VALUE)
                stepOpens = tag.getLongOr("stepOpens", Long.MAX_VALUE)
                stepCloses = tag.getLongOr("stepCloses", Long.MAX_VALUE)
                stirFrom = tag.getLongOr("stirFrom", 0L)
                stirDue = tag.getLongOr("due", 0L)
                allowance = tag.getIntOr("allowance", 0)
                selection?.let { id ->
                    stageTitle = Component.translatable("brew.rootandremedy.stage",
                        Medicine.name(id), brew.stage, tag.getIntOr("steps", 0))
                }
                ingredient = ItemStack(BuiltInRegistries.ITEM.byId(tag.getIntOr("ingredient", 0)))
                addedAt = tag.getLongOr("addedAt", 0L)
                lastStir = tag.getLongOr("lastStir", 0L)
                previousStir = tag.getLongOr("previousStir", 0L)
                earlierStir = tag.getLongOr("earlierStir", 0L)
            }
            return
        }
        if (tag.read("owner", UUIDUtil.CODEC).isEmpty) return reset()
        owner = tag.read("owner", UUIDUtil.CODEC).orElseThrow()
        selection = tag.getStringOr("recipe", "").takeIf { it.isNotEmpty() }?.let(Identifier::tryParse)
        lastUse = tag.getLongOr("lastUse", 0L)
        lastStir = tag.getLongOr("lastStir", 0L)
        revolutions = tag.getIntOr("revolutions", 0)
        revision = tag.getIntOr("revision", 0)
        color = tag.getIntOr("color", 0)
        bottles = tag.getIntOr("bottles", 0).coerceIn(0, 16)
        if (bottles > 0 && !items[0].has(RemedyComponents.batch) && !items[0].`is`(Medicine.item("pressed_oil"))) return reset()
        brew = Brewing(tag.getIntOr("size", 0).coerceIn(1, 4))
        brew.limitReason = tag.getStringOr("limitReason", "")
        brew.ceiling = Quality.entries.getOrElse(tag.getIntOr("ceiling", 0)) { Quality.RUINED }
        brew.stage = tag.getIntOr("stage", 0).coerceIn(0, 12)
        brew.elapsed = tag.getIntOr("elapsed", 0).coerceIn(0, 3602)
        brew.samples = tag.getIntOr("samples", 0).coerceIn(0, 48000)
        brew.heat = tag.getIntOr("heat", 0).coerceIn(100, 1050)
        brew.flame = tag.getIntOr("flame", 0).coerceIn(200, 950)
        brew.fire = tag.getIntOr("fire", 0).coerceIn(0, 4)
        brew.peakHeat = if (tag.getInt("peakHeat").isPresent) tag.getIntOr("peakHeat", 0).coerceIn(0, 1050) else brew.heat
        practice = tag.getIntOr("practice", 0).coerceIn(0, 100)
        brew.restCredit = tag.getIntOr("restCredit", 0).coerceIn(0, 24)
        brew.strain = tag.getIntOr("strain", 0).coerceIn(0, 100)
        brew.mixing = BrewRecipe.recipes[selection]?.mixing(practice)
        brew.rushed = tag.getIntOr("rushed", 0).coerceIn(0, 3)
        brew.bellowsAllowance = tag.getIntOr("bellowsAllowance", 20).coerceIn(0, 20)
        brew.sinceStir = tag.getIntOr("sinceStir", 0).coerceIn(0, 3602)
        brew.preparation = tag.getIntOr("preparation", 0).coerceIn(0, 1200)
        brew.temperature = tag.getIntOr("temperature", 0).coerceIn(0, 4800000)
        brew.stirring = tag.getIntOr("stirring", 0).coerceIn(-34000000, 4800000)
        brew.timing = tag.getIntOr("timing", 0).coerceIn(0, 1100)
    }
}

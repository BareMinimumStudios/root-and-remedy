package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.bareminimumstudios.rootandremedy.apothecary.Batch
import com.bareminimumstudios.rootandremedy.apothecary.KettleIngredients
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.Roast
import com.bareminimumstudios.rootandremedy.apothecary.Steeping
import com.bareminimumstudios.rootandremedy.compat.IngredientBridge
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderGetter
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.TagKey
import net.minecraft.util.Prediction
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.material.PushReaction
import net.minecraft.world.level.storage.ValueInput
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

class KettleBlock(properties: Properties) : FacingWorkstation(properties.pushReaction(PushReaction.IMMOVEABLE),
    box(0.0, 0.0, 0.0, 16.0, 13.5, 16.0), ::TeaKettle, true)

class TeaKettle(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.kettle, pos, state, KettleIngredients.SLOTS) {
    private val claim = StationClaim()
    internal override fun reservedForOther(player: Player, now: Long) = claim.reservedForOther(player, now)
    val facing get() = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING)
    var open = false
        private set
    var lidAt = -100L
        private set
    var waterContainer = ItemStack.EMPTY
        private set
    var waterAt = -100L
        private set
    var addedSlot = 0
        private set
    var addedAt = -100L
        private set
    var servings = 0
        private set
    var brewMastery = 0
        private set
    val infusion get() = KettleInfusions.find(blend)
    var elapsed = 0
        private set
    var running = false
        private set
    var finished = false
        private set
    var blend: Identifier? = null
        private set
    var color = 0x6199af
        private set
    var steep = Steeping(80, 120)
        private set
    private var source = false
    val heated get() = source
    var roastTicks = -1
        private set
    val roast get() = if (roastTicks < 0) null else Roast.at(roastTicks)
    val ready get() = steep.ready(elapsed)
    val bitter get() = steep.bitter(elapsed)
    private var pitcherBase = false
    val pitcher get() = pitcherBase || TeaBlend.pitcher(blend)
    fun canPour(stack: ItemStack) = if (pitcher) TeaBlend.jug(stack) && !stack.has(RemedyComponents.batch)
        else (TeaBlend.teapot(stack) && !stack.has(RemedyComponents.batch)) ||
            (TeaBlend.emptyCup(stack) && !TeaBlend.glass(stack))
    var pourRecipe: Identifier? = null
        private set
    var poured = 1
        private set
    val basePortions get() = portions(0)
    val incomplete get() = KettleIngredients.incomplete(servings) { !items[it].isEmpty }

    private fun portions(slot: Int) = KettleIngredients.portions(slot, servings) { !items[it].isEmpty }

    fun ingredientProgress(): Component? = incomplete?.let {
        Component.translatable("tea.rootandremedy.portions", items[it].hoverName, portions(it), servings)
    }

    fun infusionPreview(candidate: ItemStack? = null): Component? {
        if (!RootAndRemedy.config.infusionHints.get() || !open || running || finished) return null
        val tea = KettleInfusions.base(blend) ?: return null
        val name = Component.translatable("tea.rootandremedy.${tea.id}")
        val herb = Component.translatable("block.rootandremedy.${tea.herb}")
        val missingHerb = items[1].isEmpty
        val missingHoney = items[2].isEmpty
        return when {
            candidate != null && !candidate.isEmpty && (
                missingHerb && candidate.`is`(flavors) && !KettleInfusions.accepts(tea, candidate) ||
                    missingHoney && StationInputs.sugar(candidate)
            ) -> Component.translatable("work.rootandremedy.plain_tea", herb)
            missingHerb && missingHoney -> null
            (0 until servings).any { row ->
                val offset = row * KettleIngredients.COLUMNS
                (!missingHerb && !KettleInfusions.accepts(tea, items[offset + 1])) ||
                    (!missingHoney && !Medicine.isHoney(items[offset + 2]))
            } -> Component.translatable("work.rootandremedy.plain_tea", herb)
            missingHerb -> Component.translatable("work.rootandremedy.add_dried", name, herb)
            missingHoney -> Component.translatable("work.rootandremedy.add_honey", name)
            else -> Component.translatable("work.rootandremedy.tea_level", name, KettleInfusions.level(tea))
        }
    }

    val hint get() = when {
        roast == Roast.BURNT -> "burnt"
        roast != null && !heated -> "fuel"
        roast == Roast.RAW -> "roasting"
        roast != null -> "collect"
        finished && pitcher && bitter -> "bitter_pitcher"
        finished && pitcher -> "pitcher"
        finished && bitter -> "bitter"
        finished -> "serve"
        running && !heated && !ready -> "fuel"
        running && ready -> "lift"
        running -> "steep"
        !open && servings == 0 -> "start"
        !open -> "lid"
        servings == 0 -> "water"
        blend == null -> "leaves"
        incomplete != null -> "more"
        !heated -> "fuel"
        else -> "close"
    }

    private fun lid(level: ServerLevel) {
        open = !open
        lidAt = level.gameTime
        sound(level, SoundEvents.LANTERN.placeSound().orElseThrow().value(), 0.45f, if (open) 1.42f else 1.08f)
    }

    private fun reset() {
        items.clear()
        waterContainer = ItemStack.EMPTY
        waterAt = -100L
        roastTicks = -1
        servings = 0
        blend = null
        pitcherBase = false
        color = 0x6199af
        brewMastery = 0
        elapsed = 0
        running = false
        finished = false
    }

    override fun drop(level: ServerLevel) {
        // Once heating starts the ingredients belong to the liquid.
        if (!running && !finished) super.drop(level)
        reset()
    }

    internal val hasHeatSource get() = level?.let(::fire) == true

    private fun fire(level: Level): Boolean {
        val below = level.getBlockState(blockPos.below())
        if (!below.`is`(heaters) && !below.`is`(farmStove)) return false
        return below.getOptionalValue(BlockStateProperties.LIT).orElse(true)
    }

    private fun add(level: ServerLevel, player: Player): Boolean {
        val held = player.mainHandItem
        if (!IngredientBridge.accepts(held) || held.has(RemedyComponents.batch) && !Medicine.isHoney(held)) return false
        val partial = incomplete
        val slot = when {
            partial != null -> {
                val addingMilk = partial == 2 && TeaBlend.isCoffee(blend) && StationInputs.milkReturn(items[partial]) != null
                if (addingMilk) {
                    if (StationInputs.milkReturn(held) == null) return false
                } else if (!held.`is`(items[partial].item)) return false
                if (partial == 0 && TeaBlend.recipes[blend]?.accepts(held) != true) return false
                if (partial != 0 && held.has(RemedyComponents.ground)) return false
                if (partial == 2 && Medicine.isHoney(items[partial]) && !Medicine.isHoney(held)) return false
                partial
            }
            blend == null -> {
                val entry = TeaBlend.recipes.entries.firstOrNull { it.value.accepts(held) } ?: return false
                blend = entry.key
                steep = entry.value.steep
                color = entry.value.color
                0
            }
            held.has(RemedyComponents.ground) -> return false
            items[1].isEmpty && held.`is`(flavors) -> 1
            items[2].isEmpty && (StationInputs.sugar(held) || Medicine.isHoney(held) ||
                (TeaBlend.isCoffee(blend) && StationInputs.milkReturn(held) != null)) -> 2
            else -> return false
        }
        val start = portions(slot)
        val count = minOf(servings - start, if (player.isCreative) servings else held.count)
        for (row in start until start + count) items[row * KettleIngredients.COLUMNS + slot] = held.copyWithCount(1)
        if (!player.isCreative) held.shrink(count)
        addedSlot = start * KettleIngredients.COLUMNS + slot
        addedAt = level.gameTime
        sound(level, SoundEvents.FISHING_BOBBER_SPLASH, 0.24f, 1.67f)
        return true
    }

    private fun start(level: ServerLevel, player: Player): Boolean {
        // An idle kettle can outlive a datapack reload or a change to the server rules.
        val recipe = TeaBlend.recipes[blend] ?: return false
        if (servings !in 1..KettleIngredients.CAPACITY) return false
        for (row in 0 until servings) {
            val offset = row * KettleIngredients.COLUMNS
            val base = items[offset]
            val flavor = items[offset + 1]
            val sweetener = items[offset + 2]
            if (base.isEmpty || !base.`is`(items[0].item) || !recipe.accepts(base) || base.has(RemedyComponents.batch)) return false
            if (!flavor.isEmpty && (!flavor.`is`(flavors) || !IngredientBridge.accepts(flavor) ||
                    flavor.has(RemedyComponents.ground) || flavor.has(RemedyComponents.batch))) return false
            if (!sweetener.isEmpty && (!IngredientBridge.accepts(sweetener) || sweetener.has(RemedyComponents.ground) ||
                    sweetener.has(RemedyComponents.batch) && !Medicine.isHoney(sweetener))) return false
        }
        val extra = items[2]
        val milk = TeaBlend.isCoffee(blend) && StationInputs.milkReturn(extra) != null
        val returns = mutableListOf<ItemStack>()
        if (StationInputs.sugar(extra)) {
            if ((0 until servings).any { !StationInputs.sugar(items[it * KettleIngredients.COLUMNS + 2]) }) return false
        } else if (!extra.isEmpty) {
            for (row in 0 until servings) {
                val dose = items[row * KettleIngredients.COLUMNS + 2]
                val empty = when {
                    milk -> StationInputs.milkReturn(dose)
                    dose.`is`(Medicine.item("honey_jar")) && Medicine.isHoney(dose) -> ItemStack(Items.GLASS_BOTTLE)
                    else -> StationInputs.honeyReturn(dose)
                } ?: return false
                if (!empty.isEmpty) returns.add(empty)
            }
            if (!player.canReceiveContainers(returns)) return false
        }
        val special = KettleInfusions.match(blend, servings, items)
        if (special != null) brewMastery = ApothecaryProgress.get(level.server).level(player.uuid)
        // Sweetening or mixing changes the recipe ID, but the base still needs a pitcher.
        pitcherBase = TeaBlend.pitcher(blend)
        val coffee = TeaBlend.coffee(blend)
        if (coffee != null && milk) {
            color = 0xba8054
            blend = remedyId(coffee.milk)
        } else if (!extra.isEmpty || !items[1].isEmpty) {
            val berries = StationInputs.berries(items[1])
            val tone = when {
                berries -> 0xc53457
                !items[1].isEmpty -> 0x99a935
                else -> 0xffad32
            }
            color = ((color and 0xfefefe) + (tone and 0xfefefe)) shr 1
            blend = remedyId(when {
                special != null -> special.id
                coffee != null -> coffee.sweet
                berries -> "berry_blend"
                !items[1].isEmpty -> "herbal_blend"
                Medicine.isHoney(extra) -> "honey_blend"
                else -> "sweet_blend"
            })
        }
        if (!player.isCreative) returns.forEach { player.inventory.placeItemBackInInventory(it, Prediction.SERVER_ONLY) }
        items.clear()
        running = true
        return true
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        interact(level, player, hit)
    }

    fun closeIdle(level: ServerLevel, player: ServerPlayer) {
        if (!open || running || finished || roastTicks >= 0 || reservedForOther(player, level.gameTime)) return
        lid(level)
        publish(level, player)
    }

    fun interact(level: ServerLevel, player: Player, hit: BlockHitResult?, lidOnly: Boolean = false) {
        val now = level.gameTime
        if (hit == null && !lidOnly && roastTicks < 0) return
        if (lidOnly && (finished || roastTicks >= 0)) return
        if (now - pourAt in 0..31 || now - lidAt in 0..8 || claim.busy(player, now)) return
        val held = if (lidOnly) ItemStack.EMPTY else player.mainHandItem
        source = fire(level)
        when {
            hit != null && player.isShiftKeyDown && held.isEmpty -> {
                drop(level)
                if (open) lid(level)
                sound(level, SoundEvents.BUCKET_EMPTY, 0.42f, 1.18f)
            }
            finished -> {
                if (!canPour(held)) return
                val side = facing.counterClockWise
                val point = (hit ?: return).location.subtract(Vec3.atCenterOf(blockPos))
                if (point.x * side.stepX + point.z * side.stepZ > -0.12) return
                val drink = ItemStack(held.item)
                val quality = if (bitter) Quality.POOR else infusion?.let {
                    it.grade(brewMastery, KettleInfusions.level(it), steep.progress(elapsed) - steep.ticks, KettleInfusions.window(it))
                } ?: Quality.STANDARD
                drink.set(RemedyComponents.batch, Batch(blend ?: return, quality, steep.accuracy(elapsed), color))
                val wholeBatch = pitcher || TeaBlend.teapot(held)
                val amount = if (wholeBatch) servings else 1
                if (wholeBatch) drink.set(RemedyComponents.servings, amount)
                if (!player.canReceive(drink, 1)) return
                pourRecipe = blend
                poured = amount
                startPour(now, color, drink)
                exchange(player, drink)
                servings -= poured
                if (servings == 0) reset()
            }
            roastTicks >= 0 -> {
                if (!take(0, player)) return
                reset()
                sound(level, SoundEvents.BUNDLE_REMOVE_ONE, 0.6f, 1.05f)
            }
            servings == 0 && held.`is`(beans) && IngredientBridge.accepts(held) &&
                !held.has(RemedyComponents.ground) && !held.has(RemedyComponents.batch) -> {
                if (!open) lid(level)
                val count = minOf(held.count, Roast.CAPACITY)
                items[0] = held.copyWithCount(count)
                if (!player.isCreative) held.shrink(count)
                addedAt = now
                roastTicks = 0
                sound(level, SoundEvents.GRASS.placeSound().orElseThrow().value(), 0.6f, 1.3f)
            }
            running -> {
                if (!held.isEmpty || !ready) return
                running = false
                finished = true
                lid(level)
            }
            held.isEmpty -> {
                if (open && blend != null) {
                    if (!heated || incomplete != null) return
                    if (!start(level, player)) return
                }
                lid(level)
            }
            servings == 0 && (held.isWaterBottle() || StationInputs.waterReturn(held) != null) -> {
                val bottle = held.isWaterBottle()
                val container = if (bottle) ItemStack(Items.GLASS_BOTTLE) else StationInputs.waterReturn(held) ?: return
                val visual = ItemStack(held.item)
                if (!player.isCreative && !exchange(player, container)) return
                if (!open) lid(level)
                servings = KettleIngredients.servings(!bottle)
                waterContainer = visual
                waterAt = now
                sound(level, SoundEvents.BUCKET_EMPTY, 0.48f, 1.15f)
            }
            open && servings > 0 && incomplete == null && blend != null &&
                (held.`is`(items[0].item) || TeaBlend.recipes[blend]?.base?.test(held) == true) -> {
                player.sendOverlayMessage(Component.translatable("work.rootandremedy.same_leaf"))
                return
            }
            open && servings > 0 && add(level, player) -> Unit
            else -> {
                player.sendOverlayMessage(ingredientProgress() ?: Component.translatable("work.rootandremedy.kettle_$hint"))
                return
            }
        }
        claim.update(if (servings > 0 || roastTicks >= 0) player else null, now)
        publish(level, player)
    }

    override fun tick(level: ServerLevel) {
        val age = level.gameTime - pourAt
        if (age == 9L) sound(level, SoundEvents.BOTTLE_FILL, 0.6f, 0.94f)
        if (age == 25L) sound(level, SoundEvents.DECORATED_POT.placeSound().orElseThrow().value(), 0.3f, 1.35f)
        if ((servings == 0 && roastTicks < 0) || finished) return
        run {
            val lit = fire(level)
            if (source != lit) {
                source = lit
                publish(level)
            }
        }
        if (!heated && !(running && ready)) return
        val enhanced = RootAndRemedy.config.stationFeedback.get()
        val current = roast
        if (current != null) {
            val next = current.next ?: return
            roastTicks++
            saveProgress(level)
            if (roastTicks == next.ticks) {
                // Replace the actual stack so breaking the kettle cannot refund a spent bean.
                items[0] = ItemStack(Medicine.item(next.item), items[0].count)
                sound(level, if (next == Roast.BURNT) SoundEvents.FIRE_EXTINGUISH else SoundEvents.CAMPFIRE_CRACKLE,
                    0.48f, if (next == Roast.BURNT) 0.85f else 1.45f - next.ordinal * (if (enhanced) 0.22f else 0.15f))
                publish(level)
            } else if (roastTicks % 10 == 0) {
                if (roastTicks % 30 == 0) sound(level, SoundEvents.CAMPFIRE_CRACKLE, 0.21f, 1.25f - current.ordinal * 0.1f)
                publish(level)
            }
            val burnt = roast == Roast.BURNT
            if (burnt || roastTicks % (if (enhanced && current.ordinal >= 2) 20 else 40) == 0) {
                val spout = facing.clockWise
                level.sendParticles(if (burnt) ParticleTypes.SMOKE else ParticleTypes.WHITE_ASH,
                    blockPos.x + 0.5 + spout.stepX * 0.391, blockPos.y + 0.61,
                    blockPos.z + 0.5 + spout.stepZ * 0.391, if (burnt) 2 else 1, 0.025, 0.02, 0.025, 0.008)
            }
            return
        }
        if (!running) return
        elapsed++
        saveProgress(level)
        val stage = steep.progress(elapsed)
        if (elapsed % 10 == 0) {
            publish(level)
            if (stage > 0) {
                if (enhanced && stage >= steep.ticks - 30) {
                    val spout = facing.clockWise
                    level.sendParticles(ParticleTypes.CLOUD, blockPos.x + 0.5 + spout.stepX * 0.4,
                        blockPos.y + 0.67, blockPos.z + 0.5 + spout.stepZ * 0.4,
                        if (ready) 2 else 1, 0.02, 0.03, 0.02, 0.012)
                }
                level.sendParticles(ParticleTypes.WHITE_ASH, blockPos.x + 0.5 + facing.clockWise.stepX * 0.391,
                    blockPos.y + 0.61, blockPos.z + 0.5 + facing.clockWise.stepZ * 0.391, 0, 0.0, 0.025, 0.0, 0.4)
                if (elapsed % (if (enhanced && stage >= steep.ticks - 40) 10 else 40) == 0) {
                    sound(level, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.28f, if (enhanced) 0.9f + 0.5f * stage / steep.ticks else 1.22f)
                }
            }
        }
        if (ready && infusion?.let { stage == steep.ticks + KettleInfusions.window(it) + 1 } == true) publish(level)
        if (stage == steep.ticks || stage == steep.ticks + 4) {
            sound(level, SoundEvents.NOTE_BLOCK_FLUTE.value(), 0.65f, if (stage == steep.ticks) 1.35f else 1.61f)
            publish(level)
        }
        if (bitter) {
            color = 0x72432a
            finished = true
            running = false
            sound(level, SoundEvents.FIRE_EXTINGUISH, 0.25f, 1.2f)
            publish(level)
        }
    }

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        claim.save(tag)
        if (roastTicks >= 0) tag.putInt("roastTicks", roastTicks)
        tag.putBoolean("open", open)
        tag.putInt("servings", servings)
        tag.putInt("brewMastery", brewMastery)
        tag.putInt("elapsed", elapsed)
        tag.putBoolean("running", running)
        tag.putBoolean("finished", finished)
        tag.putBoolean("pitcherBase", pitcherBase)
        tag.putBoolean("source", source)
        tag.putInt("color", color)
        tag.putInt("heat", steep.degrees)
        tag.putInt("ticks", steep.ticks)
        blend?.let { tag.putString("blend", it.toString()) }
    }

    override fun renderTag(registries: HolderGetter.Provider) = super.renderTag(registries).apply {
        claim.hide(this)
        pourRecipe?.let { putString("pourRecipe", it.toString()) }
        putInt("poured", poured)
        putLong("lid", lidAt)
        putInt("waterItem", BuiltInRegistries.ITEM.getId(waterContainer.item))
        putLong("water", waterAt)
        putInt("addedSlot", addedSlot)
        putLong("added", addedAt)
    }

    override fun loadAdditional(tag: ValueInput) {
        super.loadAdditional(tag)
        claim.load(tag)
        pourRecipe = tag.getStringOr("pourRecipe", "").takeIf { it.isNotEmpty() }?.let(Identifier::tryParse)
        poured = tag.getIntOr("poured", 0).coerceIn(1, 3)
        open = tag.getBooleanOr("open", false)
        servings = tag.getIntOr("servings", 0).coerceIn(0, KettleIngredients.CAPACITY)
        brewMastery = tag.getIntOr("brewMastery", 0).coerceIn(0, 100)
        elapsed = tag.getIntOr("elapsed", 0).coerceIn(0, 800)
        running = tag.getBooleanOr("running", false)
        finished = tag.getBooleanOr("finished", false)
        pitcherBase = tag.getBooleanOr("pitcherBase", false)
        source = tag.getBooleanOr("source", false)
        color = tag.getIntOr("color", 0) and 0xffffff
        steep = Steeping(tag.getIntOr("heat", 0).coerceIn(60, 95), tag.getIntOr("ticks", 0).coerceIn(40, 600))
        blend = Identifier.tryParse(tag.getStringOr("blend", "")).takeIf { tag.getString("blend").isPresent }
        lidAt = if (tag.getInt("lid").isPresent) tag.getLongOr("lid", 0L) else -100L
        waterContainer = ItemStack(BuiltInRegistries.ITEM.byId(tag.getIntOr("waterItem", 0)))
        waterAt = if (tag.getLong("water").isPresent) tag.getLongOr("water", 0L) else -100L
        addedSlot = tag.getIntOr("addedSlot", 0).coerceIn(items.indices)
        addedAt = if (tag.getLong("added").isPresent) tag.getLongOr("added", 0L) else -100L
        roastTicks = if (tag.getInt("roastTicks").isPresent && servings == 0 && !items[0].isEmpty)
            tag.getIntOr("roastTicks", 0).coerceIn(0, Roast.BURNT.ticks) else -1
        if ((running || finished) && (blend == null || servings == 0)) reset()
    }

    companion object {
        private val beans = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "herbs/coffee_beans"))
        private val farmStove = ResourceKey.create(Registries.BLOCK, Identifier.parse("farm_and_charm:stove"))
        private val heaters = TagKey.create(Registries.BLOCK, remedyId("kettle_heaters"))
        private val flavors = TagKey.create(Registries.ITEM, remedyId("tea_flavors"))
    }
}

internal fun ItemStack.isWaterBottle() = `is`(Items.POTION) && get(DataComponents.POTION_CONTENTS)?.`is`(Potions.WATER) == true
internal fun ItemStack.emptyVessel() = !has(RemedyComponents.batch)

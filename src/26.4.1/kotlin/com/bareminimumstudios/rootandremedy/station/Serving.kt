package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.itemProperties
import net.minecraft.util.Prediction
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Batch
import com.bareminimumstudios.rootandremedy.apothecary.Caffeinated
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.TablePour
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderGetter
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.RandomSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.ItemUseAnimation
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING
import net.minecraft.world.level.material.PushReaction
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.minecraft.world.phys.BlockHitResult

open class DrinkwareItem(block: Block, name: String) : BlockItem(block, itemProperties(name).useBlockDescriptionPrefix().stacksTo(8)) {
    override fun getName(stack: ItemStack): Component {
        val batch = stack.get(RemedyComponents.batch) ?: return super.getName(stack)
        val drink = Component.translatableWithFallback(batch.recipe.toLanguageKey("tea"), batch.recipe.path)
        if (stack.`is`(PreparationStations.block("teapot").asItem())) return Component.translatable(
            "tea.rootandremedy.pot", drink, stack.get(RemedyComponents.servings) ?: 1)
        if (TeaBlend.jug(stack)) return Component.translatable("tea.rootandremedy.pitcher",
            if (batch.quality == Quality.POOR) Component.translatable("tea.rootandremedy.bitter", drink) else drink,
            stack.get(RemedyComponents.servings) ?: 1)
        return if (batch.quality == Quality.POOR) Component.translatable("tea.rootandremedy.bitter", drink) else drink
    }
}

class CupItem(block: Block, name: String) : DrinkwareItem(block, name) {
    override fun getUseDuration(stack: ItemStack, entity: LivingEntity) = 24
    override fun getUseAnimation(stack: ItemStack) = ItemUseAnimation.DRINK
    override fun useOn(context: UseOnContext): InteractionResult {
        if (!context.itemInHand.has(RemedyComponents.batch)) return super.useOn(context)
        if (!context.isSecondaryUseActive) return InteractionResult.PASS
        // Sneaking bypasses normal block interaction. Add to the clicked set before trying to place above it.
        val level = context.level
        val pos = context.clickedPos
        if (level.getBlockState(pos).block !is CupBlock) return super.useOn(context)
        val player = context.player ?: return InteractionResult.FAIL
        if (context.hand != InteractionHand.MAIN_HAND || !player.mayBuild() || player.isSpectator ||
            !level.mayInteract(player, pos) || !player.isWithinBlockInteractionRange(pos, 0.0)) return InteractionResult.FAIL
        if (level is ServerLevel) (level.getBlockEntity(pos) as? Serving)?.addCup(level, player)
        return InteractionResult.SUCCESS
    }

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult =
        if (player.getItemInHand(hand).has(RemedyComponents.batch)) ItemUtils.startUsingInstantly(level, player, hand)
        else InteractionResult.PASS

    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        if (level !is ServerLevel || entity !is Player || entity.isCreative || !stack.has(RemedyComponents.batch)) return stack
        val batch = stack.get(RemedyComponents.batch) ?: return stack
        KettleInfusions.effect(batch)?.let { entity.addEffect(it) }
        if (batch.quality >= Quality.STANDARD) TeaBlend.coffee(batch.recipe)?.let { Caffeinated.drink(entity, it) }
        stack.shrink(1)
        if (stack.isEmpty) return ItemStack(this)
        entity.inventory.placeItemBackInInventory(ItemStack(this), Prediction.SERVER_ONLY)
        return stack
    }
}

open class ServingBlock(properties: Properties, size: Double, height: Double) : Workstation(properties.pushReaction(PushReaction.IMMOVEABLE),
    box(8 - size, 0.0, 8 - size, 8 + size, height, 8 + size), ::Serving) {
    // Animate close to each viewer without ticking every placed cup on the server.
    override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
        if (this !is CupBlock || random.nextInt(5) != 0 || !RootAndRemedy.config.stationFeedback.get()) return
        val set = level.getBlockEntity(pos) as? Serving ?: return
        if (!TeaBlend.isCoffee(set.drink?.recipe) || level.gameTime - set.placedAt < 9) return
        val front = state.getValue(HORIZONTAL_FACING)
        val side = front.counterClockWise
        val spread = if (set.servings <= 1) 0.0 else TablePour.PAIR_OFFSET / 16.0 * (if (random.nextBoolean()) 1 else -1)
        val forward = if (set.servings == 3) TablePour.SET_FORWARD / 16.0 else 0.0
        val height = if (state.`is`(PreparationStations.block("tea_glass"))) 0.33 else 0.22
        level.addParticle(ParticleTypes.WHITE_SMOKE,
            pos.x + 0.5 + side.stepX * spread + front.stepX * forward, pos.y + height,
            pos.z + 0.5 + side.stepZ * spread + front.stepZ * forward, 0.0, 0.025, 0.0)
    }

    override fun getDrops(state: BlockState, params: LootParams.Builder): MutableList<ItemStack> {
        val drops = super.getDrops(state, params)
        val table = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) as? Serving ?: return drops
        val index = drops.indexOfFirst { it.`is`(asItem()) }
        if (index >= 0 && asItem() is DrinkwareItem) {
            drops[index] = table.container()
            if (table.single) for (slot in 0 until table.servings - 1) drops.add(table[slot].copy())
        }
        return drops
    }

    override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
        if (level is ServerLevel && stack.item is DrinkwareItem) {
            val table = level.getBlockEntity(pos) as? Serving ?: return
            table.placed(level, stack)
        }
    }
}

/** The base drink is saved separately for old worlds. Only additional physical cups occupy slots. */
class Serving(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.serving, pos, state, 2) {
    val single get() = blockState.block.asItem() is CupItem
    var drink: Batch? = null
        private set
    var servings = 0
        private set

    var placedAt = -100L
        private set
    var servedRecipe: Identifier? = null
        private set

    fun placed(level: ServerLevel, stack: ItemStack) {
        placedAt = level.gameTime
        val batch = stack.get(RemedyComponents.batch)
        if (batch != null) fill(level, batch, stack.get(RemedyComponents.servings) ?: 1)
        else publish(level)
    }

    // Block loot already includes the extra cups. A pickup must never spill them again.
    override fun drop(level: ServerLevel) = Unit

    fun container() = ItemStack(blockState.block).also { stack ->
        drink?.let { batch ->
            stack.set(RemedyComponents.batch, batch)
            if (!single) stack.set(RemedyComponents.servings, servings)
        }
    }

    private fun matches(batch: Batch, other: Batch) =
        batch.recipe == other.recipe && batch.color == other.color && batch.quality == other.quality

    private fun updateSet(level: ServerLevel) {
        level.setBlock(blockPos, blockState.setValue(CupBlock.COUNT, servings), Block.UPDATE_ALL)
        publish(level)
        sound(level, SoundEvents.DECORATED_POT.placeSound().orElseThrow().value(), 0.48f, 1.15f)
    }

    fun addCup(level: ServerLevel, player: Player) {
        val held = player.mainHandItem
        val incoming = held.get(RemedyComponents.batch) ?: return
        if (!single || servings >= 3 || !held.`is`(blockState.block.asItem()) ||
            drink?.let { matches(it, incoming) } != true) {
            player.sendOverlayMessage(Component.translatable("tea.rootandremedy.match"))
            return
        }
        items[servings - 1] = held.copyWithCount(1)
        if (!player.isCreative) held.shrink(1)
        servings++
        placedAt = level.gameTime
        updateSet(level)
    }

    internal fun fill(level: ServerLevel, batch: Batch, count: Int = 1) {
        drink = batch
        servings = (servings + count).coerceIn(1, if (single) 1 else 3)
        publish(level)
    }

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val held = player.mainHandItem
        val batch = drink
        if (level.gameTime - pourAt in 0 until TablePour.TICKS) return
        if ((single || blockState.block.asItem() is DrinkwareItem && player.isShiftKeyDown) && held.isEmpty) {
            if (single && servings > 1) {
                if (!take(servings - 2, player)) return
                placedAt = -100L
                servings--
                updateSet(level)
                return
            }
            val stack = container()
            if (player.canReceive(stack) && level.removeBlock(blockPos, false)) player.inventory.placeItemBackInInventory(stack, Prediction.SERVER_ONLY)
            return
        }
        val incoming = held.get(RemedyComponents.batch)
        if (single && batch != null && incoming != null && TeaBlend.cup(held)) {
            addCup(level, player)
            return
        }
        val pitcher = blockState.`is`(PreparationStations.block("jug"))
        if ((TeaBlend.glass(held) && !pitcher) ||
            (blockState.`is`(PreparationStations.block("tea_glass")) && incoming != null)) {
            player.sendOverlayMessage(Component.translatable("tea.rootandremedy.glass_pitcher"))
            return
        }
        if (single && servings > 1) {
            player.sendOverlayMessage(Component.translatable("tea.rootandremedy.servings", servings))
            return
        }
        if (TeaBlend.cup(held) && incoming != null && servings < (if (single) 1 else 3) &&
            (batch == null || matches(batch, incoming))) {
            if (!exchange(player, ItemStack(held.item))) return
            fill(level, if (batch == null) incoming else incoming.copy(accuracy = minOf(batch.accuracy, incoming.accuracy)))
        } else if (TeaBlend.emptyCup(held) && batch != null) {
            val filledCup = ItemStack(held.item).apply { set(RemedyComponents.batch, batch) }
            if (!exchange(player, filledCup)) return
            if (!single) {
                servedRecipe = batch.recipe
                startPour(level.gameTime, batch.color, filledCup)
            }
            if (--servings == 0) drink = null
            publish(level)
        } else {
            player.sendOverlayMessage(Component.translatable("tea.rootandremedy.servings", servings))
            return
        }
        sound(level, SoundEvents.BOTTLE_FILL, 0.42f, 1.2f)
    }

    override fun saveAdditional(tag: ValueOutput) {
        super.saveAdditional(tag)
        val batch = drink ?: return
        val template = ItemStack(PreparationStations.block("teacup"))
        template.set(RemedyComponents.batch, batch)
        tag.store("drink", ItemStack.OPTIONAL_CODEC, template)
        tag.putInt("servings", servings)
    }

    override fun renderTag(registries: HolderGetter.Provider) = super.renderTag(registries).apply {
        putLong("placedAt", placedAt)
        servedRecipe?.let { putString("servedRecipe", it.toString()) }
    }

    override fun loadAdditional(tag: ValueInput) {
        super.loadAdditional(tag)
        placedAt = if (tag.getInt("placedAt").isPresent) tag.getLongOr("placedAt", 0L) else -100L
        servedRecipe = tag.getStringOr("servedRecipe", "").takeIf { it.isNotEmpty() }?.let(Identifier::tryParse)
        drink = tag.read("drink", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY).get(RemedyComponents.batch)
        val batch = drink
        servings = when {
            batch == null -> 0
            !single -> tag.getIntOr("servings", 0).coerceIn(1, 3)
            else -> 1 + items.takeWhile { stack ->
                stack.count == 1 && stack.`is`(blockState.block.asItem()) &&
                    stack.get(RemedyComponents.batch)?.let { matches(batch, it) } == true
            }.size
        }
    }
}

internal fun exchange(player: Player, result: ItemStack): Boolean {
    if (!player.canReceive(result, 1)) return false
    if (!player.isCreative) player.mainHandItem.shrink(1)
    if (player.mainHandItem.isEmpty) player.setItemInHand(InteractionHand.MAIN_HAND, result)
    else player.inventory.placeItemBackInInventory(result, Prediction.SERVER_ONLY)
    return true
}

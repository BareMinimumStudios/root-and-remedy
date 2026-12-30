package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Pressure
import com.bareminimumstudios.rootandremedy.apothecary.SteadyHand
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.NonNullList
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.util.RandomSource
import net.minecraft.world.ContainerHelper
import net.minecraft.world.Containers
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

open class Workstation(
    properties: Properties,
    private val bounds: VoxelShape,
    private val factory: (BlockPos, BlockState) -> StationInventory,
    private val ticks: Boolean = false
) : Block(properties.noOcclusion()), EntityBlock {
    // Vanilla schedules these calls only around the local player. No ambient sound packets per hive.
    override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
        when (val station = level.getBlockEntity(pos)) {
            is WoodenHive -> if (station.residents > 0 && level.isDay && !level.isRaining &&
                random.nextInt(4 * station.capacity) < station.residents) {
                level.playLocalSound(pos, SoundEvents.BEE_LOOP, SoundSource.BLOCKS,
                    0.045f + 0.06f * station.residents / station.capacity, 1.05f + random.nextFloat() * 0.16f, false)
            }
            is BrewingCauldron -> if (station.burning && random.nextInt(4) == 0) {
                level.playLocalSound(pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    0.13f + 0.025f * station.fire, 0.94f + random.nextFloat() * 0.16f, false)
            }
        }
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): StationInventory? = factory(pos, state)
    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext) = bounds

    override fun <T : BlockEntity> getTicker(level: Level, state: BlockState, type: BlockEntityType<T>): BlockEntityTicker<T>? {
        if (!ticks || level !is ServerLevel) return null
        return BlockEntityTicker { _, _, _, entity -> (entity as? StationInventory)?.tick(level) }
    }

    override fun useItemOn(
        stack: ItemStack, state: BlockState, level: Level, pos: BlockPos, player: Player,
        hand: InteractionHand, hit: BlockHitResult
    ): ItemInteractionResult {
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
        if (stack.isEmpty) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
        interact(level, pos, player, hit)
        return ItemInteractionResult.sidedSuccess(level.isClientSide)
    }

    override fun useWithoutItem(
        state: BlockState, level: Level, pos: BlockPos, player: Player, hit: BlockHitResult
    ): InteractionResult {
        interact(level, pos, player, hit)
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    internal fun interact(level: Level, pos: BlockPos, player: Player, hit: BlockHitResult) {
        if (level !is ServerLevel || player.isSpectator || !player.mayBuild() || !level.mayInteract(player, pos)) return
        if (hit.blockPos != pos || !player.canInteractWithBlock(pos, 0.0)) return
        val point = hit.location
        if (!level.getBlockState(pos).getShape(level, pos).bounds().inflate(0.0001).contains(point.x - pos.x, point.y - pos.y, point.z - pos.z)) return
        val anchor = PairedStation.anchor(level, pos)
        if (anchor != pos && (!level.mayInteract(player, anchor) || !player.canInteractWithBlock(anchor, 0.0))) return
        (level.getBlockEntity(anchor) as? StationInventory)?.use(level, player, hit)
    }

    override fun onRemove(state: BlockState, level: Level, pos: BlockPos, next: BlockState, moving: Boolean) {
        if (level is ServerLevel && !next.`is`(this)) {
            RemedyStations.beforeRemoval(level, pos)
            (level.getBlockEntity(pos) as? StationInventory)?.drop(level)
        }
        super.onRemove(state, level, pos, next, moving)
    }
}

abstract class StationInventory(
    type: BlockEntityType<*>, pos: BlockPos, state: BlockState, size: Int
) : BlockEntity(type, pos, state) {
    protected val items: NonNullList<ItemStack> = NonNullList.withSize(size, ItemStack.EMPTY)
    operator fun get(index: Int): ItemStack = items[index]

    abstract fun use(level: ServerLevel, player: Player, hit: BlockHitResult)
    open fun tick(level: ServerLevel) = Unit

    // Keep adjacent stations from competing for the same player's action bar.
    fun targetedBy(player: Player): Boolean {
        if (player.isSpectator || player.distanceToSqr(blockPos.center) >= 36) return false
        val hit = player.pick(player.blockInteractionRange().coerceAtMost(6.0), 1f, false)
        return hit is BlockHitResult && hit.type == HitResult.Type.BLOCK && PairedStation.anchor(player.level(), hit.blockPos) == blockPos
    }

    // Diegesis turns the player toward y + 0.8, above shorter blocks such as the mortar.
    // Only use this fallback inside a server-confirmed session. Trace to the actual outline
    // so intervening blocks still stop actions after a station has been opened.
    internal fun visibleInSession(player: ServerPlayer): Boolean {
        if (targetedBy(player)) return true
        val level = player.serverLevel()
        val shape = blockState.getShape(level, blockPos)
        if (shape.isEmpty) return false
        val target = shape.bounds().move(blockPos).center
        if (player.eyePosition.distanceToSqr(target) > 36.0) return false
        val hit = level.clip(ClipContext(player.eyePosition, target, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player))
        return hit.type == HitResult.Type.BLOCK && PairedStation.anchor(level, hit.blockPos) == blockPos &&
            player.canInteractWithBlock(hit.blockPos, 0.0) && level.mayInteract(player, hit.blockPos)
    }

    protected fun sound(level: ServerLevel, event: SoundEvent, volume: Float, pitch: Float) {
        level.playSound(null, blockPos, event, SoundSource.BLOCKS, volume, pitch)
    }

    // Use the same clock as PourRendering.bottle, even after the last dose clears the station.
    protected fun pourSounds(level: ServerLevel) {
        when (level.gameTime - pourAt) {
            1L -> sound(level, SoundEvents.LEVER_CLICK, 0.28f, 1.27f)
            6L -> sound(level, SoundEvents.BOTTLE_FILL, 0.42f, if (pourKind == "salve") 0.83f else 1.1f)
            18L -> sound(level, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, 0.22f, 1.22f)
            22L -> sound(level, SoundEvents.WOODEN_BUTTON_CLICK_OFF, 0.31f, 1.36f)
        }
    }

    var cue = -1L
        protected set

    var judgmentAt = -100L
        private set
    var cueReason = "miss"
        private set
    var motionAt = -100L
        private set
    var motionKey = ""
        private set

    protected fun motion(level: ServerLevel, key: String) {
        if (!RootAndRemedy.config.practiceFeedback.get()) return
        motionAt = level.gameTime
        motionKey = key
    }

    var hitCue = false
        private set

    val pressureGrace get() = RootAndRemedy.config.pressureGrace.get()
    private var hold: SteadyHand? = null

    protected fun releaseGrip() {
        hold = null
    }

    protected fun checkAim(level: ServerLevel, player: Player, x: Double, z: Double, miss: () -> Unit) {
        if (cue < 0) return
        val grip = hold ?: SteadyHand().also { hold = it }
        if (Pressure.expired(cue, level.gameTime, pressureGrace)) resolveCue(level, player, false, miss)
        else if (grip.sample(cue, level.gameTime, this is Mortar, x, z, pressureGrace)) resolveCue(level, player, true, miss)
    }

    protected fun advanceCue(level: ServerLevel, player: Player, due: Boolean, miss: () -> Unit) {
        if (Pressure.expired(cue, level.gameTime, pressureGrace)) resolveCue(level, player, false, miss)
        if (due && cue < 0) {
            cue = level.gameTime
            sound(level, SoundEvents.NOTE_BLOCK_HAT.value(), 0.32f, 1.4f)
        }
    }

    open fun moveTool(player: ServerPlayer, x: Double, z: Double, action: Int) = Unit

    protected fun expireCue(level: ServerLevel, miss: () -> Unit) {
        if (cue >= 0 && Pressure.expired(cue, level.gameTime, pressureGrace)) {
            resolveCue(level, null, false, miss)
        }
    }

    protected open fun steady() = Unit

    protected fun resolveCue(level: ServerLevel, player: Player?, pressed: Boolean, miss: () -> Unit) {
        if (cue < 0) return
        val success = pressed && Pressure.hit(cue, level.gameTime, pressureGrace)
        cueReason = if (success) "hit" else if (RootAndRemedy.config.practiceFeedback.get())
            hold?.failure(cue) ?: "late_hold" else "miss"
        hitCue = success
        sound(level, if (success) SoundEvents.NOTE_BLOCK_CHIME.value() else SoundEvents.NOTE_BLOCK_BASS.value(),
            0.38f, if (success) 1.4f else 0.78f)
        judgmentAt = level.gameTime
        cue = -1L
        if (!success) miss() else steady()
        val key = cueReason
        player?.displayClientMessage(Component.translatable("work.rootandremedy.$key"), true)
        publish(level, player)
    }

    // Timer changes must survive unloading but do not affect comparator output.
    protected fun saveProgress(level: ServerLevel) = level.blockEntityChanged(blockPos)

    // Sent only to tracking clients. Entity IDs are meaningful for this session only.
    var actor = -1
        private set

    internal open fun reservedForOther(player: Player, now: Long) = false

    // The UUID owns the batch across saves. Only the transient entity ID drives the timing HUD.
    internal fun resume(level: ServerLevel, player: ServerPlayer) {
        if (actor == player.id || reservedForOther(player, level.gameTime)) return
        actor = player.id
        level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS)
    }

    var pourAt = -100L
        private set
    var pourColor = 0
        private set

    var pourKind = ""
        private set

    protected fun startPour(now: Long, color: Int, output: ItemStack) {
        pourKind = BuiltInRegistries.ITEM.getKey(output.item).path
        pourAt = now
        pourColor = color
    }

    var actionTime = -100L
        private set

    protected fun publish(level: ServerLevel, player: Player? = null) {
        if (player != null) {
            actor = player.id
            actionTime = level.gameTime
        }
        setChanged()
        level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS)
    }

    protected fun take(index: Int, player: Player): Boolean {
        if (!player.canReceive(items[index])) return false
        val item = items.set(index, ItemStack.EMPTY)
        if (!item.isEmpty) player.inventory.placeItemBackInInventory(item)
        return true
    }

    open fun drop(level: ServerLevel) {
        for (index in items.indices) {
            val item = items.set(index, ItemStack.EMPTY)
            if (!item.isEmpty) Containers.dropItemStack(level, blockPos.x + 0.5, blockPos.y + 0.5, blockPos.z + 0.5, item)
        }
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        if (cue >= 0) tag.putLong("cue", cue)
        ContainerHelper.saveAllItems(tag, items, registries)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        cue = if (tag.contains("cue")) tag.getLong("cue") else -1L
        actor = if (tag.contains("actor")) tag.getInt("actor") else -1
        pourAt = if (tag.contains("pourAt")) tag.getLong("pourAt") else -100L
        pourColor = tag.getInt("pourColor")
        pourKind = tag.getString("pourKind")
        judgmentAt = if (tag.contains("judgmentAt")) tag.getLong("judgmentAt") else -100L
        cueReason = tag.getString("cueReason").ifEmpty { "miss" }
        motionAt = if (tag.contains("motionAt")) tag.getLong("motionAt") else -100L
        motionKey = tag.getString("motionKey")
        hitCue = tag.getBoolean("hitCue")
        actionTime = tag.getLong("actionTime")
        items.clear()
        ContainerHelper.loadAllItems(tag, items, registries)
    }

    protected open fun renderTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)

    override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag =
        renderTag(registries).apply {
            if (cue >= 0) putLong("cue", cue)
            if (motionAt >= 0) {
                putLong("motionAt", motionAt)
                putString("motionKey", motionKey)
            }
            if (judgmentAt >= 0) {
                putString("cueReason", cueReason)
                putLong("judgmentAt", judgmentAt)
                putBoolean("hitCue", hitCue)
            }
            if (pourAt >= 0) {
                putString("pourKind", pourKind)
                putLong("pourAt", pourAt)
                putInt("pourColor", pourColor)
            }
            if (actor >= 0) {
                putInt("actor", actor)
                putLong("actionTime", actionTime)
            }
        }

    override fun getUpdatePacket(): ClientboundBlockEntityDataPacket = ClientboundBlockEntityDataPacket.create(this)
}

internal fun CompoundTag.stationData(key: String): IntArray = getIntArray(key)
internal fun ItemStack.matchesReturn(other: ItemStack) = ItemStack.isSameItemSameComponents(this, other)
internal fun Player.stationWarning(message: Component) = displayClientMessage(message, true)
internal val jadeStationType get() = Workstation::class.java

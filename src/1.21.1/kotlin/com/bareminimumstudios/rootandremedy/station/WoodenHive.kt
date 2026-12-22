package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.apothecary.Pollination
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponents
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.DyedItemColor
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult

class WoodenHive(pos: BlockPos, state: BlockState) : StationInventory(PreparationStations.hive, pos, state, 1) {
    private var variety: ResourceLocation? = null
    private var total = 0
    private var remaining = 0
    private var retry = Pollination.surveyDelay(pos.x, pos.y, pos.z)
    private var filling = 0
    private var missedBlooms = 0
    var residents = 0
        private set
    var color = 0
        private set
    private var syncedAt = 0L

    fun progress(now: Long, partial: Float) =
        (1f - (filling - (now - syncedAt) - partial) / 90f).coerceIn(0f, 1f)

    override fun renderTag(registries: HolderLookup.Provider) =
        super.renderTag(registries).apply { putLong("syncedAt", level?.gameTime ?: 0L) }

    val dispensing get() = filling > 0
    val fullness get() = if (total == 0) 0 else 5 - (remaining * 5L + total - 1).div(total).toInt()

    override fun use(level: ServerLevel, player: Player, hit: BlockHitResult) {
        val held = player.mainHandItem
        if (dispensing) return
        if (held.`is`(Items.GLASS_BOTTLE) && items[0].isEmpty) {
            items[0] = held.split(1)
            sound(level, SoundEvents.DECORATED_POT_PLACE, 0.35f, 1.42f)
            publish(level, player)
        } else if (held.isEmpty && !items[0].isEmpty) {
            if (items[0].has(RemedyComponents.honey) || player.isShiftKeyDown) {
                take(0, player)
                sound(level, SoundEvents.ITEM_PICKUP, 0.28f, 1.15f)
                publish(level, player)
                return
            }
            if (variety != null && remaining == 0) {
                filling = 90
                sound(level, SoundEvents.LEVER_CLICK, 0.44f, 0.92f)
                publish(level, player)
                return
            }
        }
        val id = variety
        val status = when {
            id == null -> Component.translatable("hive.rootandremedy.flowers")
            remaining > 0 -> Component.translatable("hive.rootandremedy.progress",
                Component.translatableWithFallback(id.toLanguageKey("honey"), id.path), (remaining + 1199) / 1200)
            else -> Component.translatable("hive.rootandremedy.ready")
        }
        player.displayClientMessage(status, true)
    }

    override fun tick(level: ServerLevel) {
        if (dispensing) {
            when (filling) {
                84 -> sound(level, SoundEvents.HONEY_BLOCK_SLIDE, 0.46f, 0.82f)
                76, 53, 31 -> sound(level, SoundEvents.BOTTLE_FILL, 0.28f, 0.69f + (76 - filling) * 0.01f)
                67, 43, 19 -> sound(level, SoundEvents.HONEY_BLOCK_STEP, 0.36f, 0.96f)
                7 -> sound(level, SoundEvents.LEVER_CLICK, 0.38f, 1.19f)
            }
            if (--filling == 0) {
                val id = variety ?: return
                if (!items[0].`is`(Items.GLASS_BOTTLE)) return
                items[0] = ItemStack(Medicine.item("honey_jar")).apply {
                    set(RemedyComponents.honey, id)
                    set(DataComponents.DYED_COLOR, DyedItemColor(color, false))
                }
                remaining = 0
                total = 0
                variety = null
                sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.47f, 1.62f)
                level.sendParticles(ParticleTypes.WAX_ON, blockPos.x + 0.5, blockPos.y + 0.4, blockPos.z + 1.12,
                    4, 0.11, 0.09, 0.12, 0.015)
                publish(level)
            } else saveProgress(level)
            return
        }
        if (variety == null) {
            if (retry > 0) {
                retry--
                return
            }
            retry = 199
            val bloom = HoneyVariety.survey(level, blockPos)
            if (bloom == null) {
                // Allow time to replant. A failed survey after harvest must not empty a colony.
                if (residents > 0 && ++missedBlooms >= 6) {
                    residents--
                    missedBlooms = 0
                    publish(level)
                }
                return
            }
            val (id, duration, bees) = bloom
            missedBlooms = 0
            residents = bees
            variety = id
            total = duration
            remaining = duration
            color = HoneyVariety.varieties.getValue(id).color
            publish(level)
            return
        }
        if (remaining == 0) return
        val before = fullness
        remaining--
        if (before != fullness) publish(level) else if (remaining % 20 == 0) saveProgress(level)
        if (remaining % 400 == 0) {
            level.playSound(null, blockPos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.35f, 1f)
            level.sendParticles(ParticleTypes.FALLING_NECTAR, blockPos.x + 0.5, blockPos.y + 0.75, blockPos.z - 0.1,
                3, 0.17, 0.09, 0.02, 0.01)
        }
    }

    override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.saveAdditional(tag, registries)
        variety?.let { tag.putString("variety", it.toString()) }
        tag.putInt("missedBlooms", missedBlooms)
        tag.putInt("residents", residents)
        tag.putInt("color", color)
        tag.putInt("total", total)
        tag.putInt("remaining", remaining)
        tag.putInt("filling", filling)
    }

    override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
        super.loadAdditional(tag, registries)
        variety = ResourceLocation.tryParse(tag.getString("variety"))
        color = tag.getInt("color")
        total = tag.getInt("total").coerceIn(0, 12_000_000)
        remaining = tag.getInt("remaining").coerceIn(0, total)
        syncedAt = tag.getLong("syncedAt")
        filling = tag.getInt("filling").coerceIn(0, 90)
        if (total == 0) variety = null
        missedBlooms = tag.getInt("missedBlooms").coerceIn(0, 5)
        residents = if (tag.contains("residents")) tag.getInt("residents").coerceIn(0, 3) else if (variety == null) 0 else 1
        if (variety == null || remaining > 0 || !items[0].`is`(Items.GLASS_BOTTLE)) filling = 0
    }
}

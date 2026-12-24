package com.bareminimumstudios.rootandremedy.station

import net.minecraft.world.phys.Vec3
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import java.util.UUID
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.entity.animal.bee.Bee
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

object BeeSettlement {
    // Entity tags survive vanilla saves, hive storage and foraging trips.
    private const val BRED = "rootandremedy.bred"

    fun markOffspring(bee: Bee) {
        if (bee.type == EntityTypes.BEE) bee.addTag(BRED)
    }

    internal fun bred(bee: Bee) = BRED in bee.entityTags()

    internal fun invites(bee: Bee): Boolean {
        val config = RootAndRemedy.config
        return if (bred(bee)) config.bredBeeSettlement.get() else config.wildBeeSettlement.get()
    }

    // A flower used elsewhere, or without sneaking, still goes through vanilla breeding.
    fun offer(bee: Bee, player: Player, hand: InteractionHand): Boolean {
        val level = bee.level()
        if (bee.type != EntityTypes.BEE || !RootAndRemedy.config.naturalColonization.get()) return false
        val at = bee.blockPosition()
        var nearest: WoodenHive? = null
        var best = 2.25 * 2.25
        for (pos in BlockPos.betweenClosed(at.offset(-3, -2, -3), at.offset(3, 1, 3))) {
            if (!level.hasChunkAt(pos) || level.getBlockState(pos).block !is PairedStation) continue
            val hive = level.getBlockEntity(pos) as? WoodenHive ?: continue
            val rear = PairedStation.facing(hive.blockState).opposite
            if ((bee.x - pos.x - 0.5) * rear.stepX + (bee.z - pos.z - 0.5) * rear.stepZ < 0.5) continue
            val distance = bee.distanceToSqr(Vec3.atCenterOf(pos.relative(rear)))
            if (distance < best) {
                nearest = hive
                best = distance
            }
        }
        val hive = nearest ?: return false
        if (level is ServerLevel) hive.colony.offer(level, bee, player, hand)
        return true
    }
}

internal class FlowerOffer(player: Player, private val hand: InteractionHand) {
    private val sender: UUID = player.uuid
    private val flower: ItemStack = player.getItemInHand(hand)

    fun owner(level: ServerLevel, hive: BlockPos, bee: Bee): Player? {
        val player = level.getPlayerByUUID(sender) ?: return null
        if (!player.isAlive || player.isSpectator || !player.mayBuild() ||
            !player.isWithinBlockInteractionRange(hive, 0.0) || !level.mayInteract(player, hive) ||
            player.getItemInHand(hand) !== flower || flower.isEmpty || !bee.isFood(flower)) return null
        val previous = bee.hivePos
        if (previous != null && !level.mayInteract(player, previous)) return null
        return player
    }

    fun finish(player: Player) {
        if (!player.isCreative) flower.shrink(1)
        player.sendOverlayMessage(Component.translatable("hive.rootandremedy.settled"))
    }

    fun cancel(level: ServerLevel) {
        level.getPlayerByUUID(sender)?.sendOverlayMessage(Component.translatable("hive.rootandremedy.cancelled"))
    }
}

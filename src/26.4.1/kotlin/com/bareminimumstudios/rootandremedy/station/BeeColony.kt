package com.bareminimumstudios.rootandremedy.station

import net.minecraft.util.ProblemReporter
import net.minecraft.world.level.storage.TagValueOutput
import net.minecraft.world.level.storage.TagValueInput
import net.minecraft.world.entity.EntitySpawnReason
import net.minecraft.core.UUIDUtil
import net.minecraft.world.level.storage.ValueOutput
import net.minecraft.world.level.storage.ValueInput
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Pollination
import java.util.EnumSet
import java.util.UUID
import net.minecraft.core.BlockPos
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.entity.ai.goal.Goal
import net.minecraft.world.entity.animal.bee.Bee
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3

/** A resident is either saved inside or flying in the world, never both. */
internal class BeeColony(private val hive: WoodenHive) {
    private val config get() = RootAndRemedy.config
    private val pos get() = hive.blockPos
    private val entrance get() = pos.relative(PairedStation.facing(hive.blockState).opposite)
    private val inside = mutableListOf<CompoundTag>()
    private var arriving: UUID? = null
    private var flowerOffer: FlowerOffer? = null
    private var inviteUntil = 0L
    private var forager: UUID? = null
    private var returnBy = 0L
    private var retried = false
    private var missing = 0
    private var nextArrival = 0L
    private var nextFlight = 0L
    private var shortageSince = -1L
    private var lastOfferSurvey = -1L
    private var offeredPlaces = 0
    val size get() = inside.size + if (forager != null) 1 else 0

    fun save(tag: ValueOutput) {
        if (inside.isNotEmpty()) tag.store("colony", CompoundTag.CODEC.listOf(), inside)
        tag.putLong("nextArrival", nextArrival)
        tag.putLong("nextFlight", nextFlight)
        if (shortageSince >= 0) tag.putLong("shortageSince", shortageSince)
        forager?.let {
            tag.store("forager", UUIDUtil.CODEC, it)
            tag.putLong("returnBy", returnBy)
            if (retried) tag.putBoolean("retried", true)
        }
    }

    fun load(tag: ValueInput) {
        inside.clear()
        arriving = null
        flowerOffer = null
        missing = 0
        for (data in tag.listOrEmpty("colony", CompoundTag.CODEC).take(Pollination.MAX_CAPACITY)) {
            val id = data.read("UUID", UUIDUtil.CODEC).orElse(null) ?: continue
            if (data.getStringOr("id", "") == "minecraft:bee" &&
                inside.none { it.read("UUID", UUIDUtil.CODEC).orElse(null) == id }) inside.add(data.copy())
        }
        nextArrival = tag.getLongOr("nextArrival", 0L)
        nextFlight = tag.getLongOr("nextFlight", 0L)
        shortageSince = if (tag.getInt("shortageSince").isPresent) tag.getLongOr("shortageSince", 0L) else -1L
        lastOfferSurvey = -1L
        forager = tag.read("forager", UUIDUtil.CODEC).orElse(null)
        returnBy = tag.getLongOr("returnBy", 0L)
        retried = tag.getBooleanOr("retried", false)
    }

    // One invitation per hive. The goal itself reserves the bee against competing invitations.
    fun survey(level: ServerLevel, places: Int, open: Boolean) {
        val now = level.gameTime
        if (!config.naturalColonization.get()) {
            cancelInvitation(level)
            forager = null
            if (open) releaseAll(level)
            return
        }
        if (!open) {
            shortageSince = -1L
            cancelInvitation(level)
            return
        }
        if (size > places) {
            if (shortageSince !in 0L..now) shortageSince = now
            if (size > hive.capacity || now - shortageSince >= config.beeShortageSeconds.get() * 20L) {
                if (forager != null) forager = null else release(level, false)
                shortageSince = now
            }
        } else shortageSince = -1L
        val flying = level.isBrightOutside && !level.isRaining
        val ready = flying && now >= nextArrival && arriving == null
        if (size < places && (config.bredBeeSettlement.get() || ready && config.wildBeeSettlement.get())) {
            invite(level, ready)
        }
        if (!flying) return
        if (size > 0 && size <= places && forager == null && now >= nextFlight) {
            if (nextFlight != 0L) release(level, true)
            nextFlight = now + 600 + level.random.nextInt(401)
        }
    }

    private fun invite(level: ServerLevel, ready: Boolean) {
        val radius = config.beeAttractionRadius.get().toDouble()
        val center = Vec3.atCenterOf(entrance)
        val nearby = level.getEntitiesOfClass(Bee::class.java, AABB(entrance).inflate(radius)) {
            it.type == EntityTypes.BEE && !it.hasHive() && it.distanceToSqr(center) <= radius * radius &&
                BeeSettlement.invites(it)
        }
        var chosen: Bee? = null
        var candidates = 0
        var priority = false
        for (bee in nearby) {
            val bred = BeeSettlement.bred(bee)
            if (bred && bee.isBaby && !bee.isLeashed && !bee.isNoAi) {
                // Renew only while a flower-supported place is available nearby.
                bee.setStayOutOfHiveCountdown(config.hiveSurveySeconds.get() * 20 + 200)
                continue
            }
            if (!ready || !bred && priority || !eligible(bee) || route(bee)?.reserved() == true) continue
            if (bred && !priority) {
                priority = true
                candidates = 0
            }
            if (level.random.nextInt(++candidates) == 0) chosen = bee
        }
        val bee = chosen ?: return
        bee.setStayOutOfHiveCountdown(400)
        arriving = bee.uuid
        inviteUntil = level.gameTime + 400
        direct(bee, level.gameTime, inviteUntil)
    }

    // Rebind a returning forager after a chunk reload. An absent bee is never recreated from a reservation.
    fun checkFlights(level: ServerLevel) {
        val now = level.gameTime
        arriving?.let { id ->
            val bee = level.getEntity(id) as? Bee
            if (now >= inviteUntil || bee == null || !canApproach(bee) ||
                flowerOffer?.let { it.owner(level, pos, bee) == null } == true) cancelInvitation(level)
        }
        forager?.let { id ->
            val bee = level.getEntity(id) as? Bee
            // Entity chunks can load a little later than the hive itself.
            missing = if (bee == null) missing + 1 else 0
            if (missing >= 5 || bee != null && !canApproach(bee)) {
                forager = null
            } else if (now >= returnBy && !retried && bee != null && now - returnBy < 100 &&
                bee.distanceToSqr(Vec3.atCenterOf(entrance)) <= 32.0 * 32.0) {
                // A crowded landing can stall navigation. Give a nearby bee one more
                // approach without keeping a permanent claim on a stranded forager.
                retried = true
                returnBy = now + 400
                bee.setStayOutOfHiveCountdown(400)
                direct(bee, now, returnBy)
            } else if (now >= returnBy) {
                forager = null
            } else if (bee != null && route(bee)?.reserved() != true) {
                direct(bee, now, returnBy)
            }
        }
    }

    private fun direct(bee: Bee, start: Long, until: Long) {
        val goal = route(bee) ?: ReturnToHive(bee).also { bee.getGoalSelector().addGoal(2, it) }
        goal.assign(pos, entrance, start, until)
    }

    private fun cancelInvitation(level: ServerLevel) {
        flowerOffer?.cancel(level)
        flowerOffer = null
        arriving = null
    }

    fun canApproach(bee: Bee): Boolean {
        if (!eligible(bee) || !config.naturalColonization.get()) return false
        if (bee.uuid == forager) return !bee.hasHive()
        if (bee.uuid != arriving) return false
        return if (flowerOffer != null) config.flowerRelocation.get() else !bee.hasHive() && BeeSettlement.invites(bee)
    }

    private fun unavailable(level: ServerLevel, offer: Boolean = false): String? {
        if (!FlightLane.clear(level, pos, hive.blockState)) return "lane"
        if (!level.isBrightOutside || level.isRaining) return "weather"
        if (size >= hive.capacity) return "full"
        if (level.gameTime < nextArrival) return "rest"
        // Multiple players can offer flowers on the same tick. Recheck at actual entry.
        if (!offer || lastOfferSurvey != level.gameTime) {
            offeredPlaces = HoneyVariety.survey(level, pos)?.places ?: 0
            lastOfferSurvey = level.gameTime
        }
        if (size >= offeredPlaces) return "flowers"
        return null
    }

    fun offer(level: ServerLevel, bee: Bee, player: Player, hand: InteractionHand) {
        fun hint(key: String) = player.sendOverlayMessage(Component.translatable("hive.rootandremedy.$key"))
        if (!config.flowerRelocation.get()) return hint("disabled")
        if (!eligible(bee)) return hint("unsuitable")
        if (arriving != null || bee.uuid == forager || route(bee)?.reserved() == true) return hint("busy")
        val offer = FlowerOffer(player, hand)
        if (offer.owner(level, pos, bee) == null || !player.isWithinEntityInteractionRange(bee, 0.0) ||
            !player.hasLineOfSight(bee)) return hint("closer")
        unavailable(level, offer = true)?.let { return hint(it) }
        flowerOffer = offer
        arriving = bee.uuid
        inviteUntil = level.gameTime + 100
        direct(bee, level.gameTime, inviteUntil)
        hint("offered")
    }

    fun expects(id: UUID) = id == arriving || id == forager

    fun enter(level: ServerLevel, bee: Bee) {
        if (!canApproach(bee)) return
        val returning = bee.uuid == forager
        val offer = if (returning) null else flowerOffer
        val owner = offer?.owner(level, pos, bee)
        if (returning) {
            if (!FlightLane.clear(level, pos, hive.blockState)) return
        } else if (level.gameTime >= inviteUntil || offer != null && owner == null || unavailable(level) != null) {
            return cancelInvitation(level)
        }
        if (inside.size >= hive.capacity || inside.any { it.read("UUID", UUIDUtil.CODEC).orElse(null) == bee.uuid }) return
        val output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess())
        if (!bee.save(output)) return
        val data = output.buildResult()
        // Change the saved home only after the bee has reached the landing board.
        if (offer != null) data.remove(Bee.TAG_HIVE_POS)
        inside.add(data)
        bee.discard()
        if (returning) {
            forager = null
        } else {
            if (offer != null && owner != null) offer.finish(owner)
            flowerOffer = null
            arriving = null
            nextArrival = level.gameTime + config.beeArrivalSeconds.get() * 20L
            if (nextFlight == 0L) nextFlight = level.gameTime + 600
        }
        level.playSound(null, entrance, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 0.65f, 1f)
        hive.arrived(level)
    }

    fun releaseAll(level: ServerLevel) {
        cancelInvitation(level)
        forager = null
        while (inside.isNotEmpty()) if (!release(level, false)) break
    }

    private fun release(level: ServerLevel, trip: Boolean): Boolean {
        val data = inside.firstOrNull() ?: return false
        if (level.getEntity(data.read("UUID", UUIDUtil.CODEC).orElse(null) ?: return false) != null) return false
        val bee = EntityTypes.BEE.create(level, EntitySpawnReason.LOAD) ?: return false
        bee.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data))
        val rear = PairedStation.facing(hive.blockState).opposite
        val exit = Vec3.atCenterOf(entrance)
        bee.snapTo(exit.x, exit.y - 0.1, exit.z, rear.toYRot(), 0f)
        if (!level.noCollision(bee)) {
            if (trip) return false
            // The entrance can be blocked when the hive is broken.
            bee.snapTo(pos.x + 0.5, pos.y + 0.1, pos.z + 0.5, rear.toYRot(), 0f)
        }
        bee.deltaMovement = Vec3(rear.stepX * 0.08, 0.03, rear.stepZ * 0.08)
        bee.dropOffNectar()
        bee.resetTicksWithoutNectarSinceExitingHive()
        bee.setStayOutOfHiveCountdown(if (trip) 1200 else 0)
        if (!level.addFreshEntity(bee)) return false
        inside.removeAt(0)
        if (trip) {
            missing = 0
            forager = bee.uuid
            retried = false
            returnBy = level.gameTime + 1200
            // Avoid a simultaneous pathfinding burst when an entire farm wakes up.
            direct(bee, level.gameTime + 320 + level.random.nextInt(161), returnBy)
        }
        level.playSound(null, pos, SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 0.6f, 1f)
        return true
    }

    private fun route(bee: Bee) = bee.getGoalSelector().availableGoals.firstNotNullOfOrNull { it.goal as? ReturnToHive }
}

private fun eligible(bee: Bee) = bee.type == EntityTypes.BEE && bee.isAlive && !bee.isNoAi &&
    !bee.isLeashed && !bee.isPassenger && !bee.isVehicle && !bee.isAngry &&
    !bee.hasStung() && !bee.isBaby && !bee.isInLove && !bee.isOnFire

/** Only invited bees get this goal. It holds no level or block entity reference across unloads. */
private class ReturnToHive(private val bee: Bee) : Goal() {
    private var home = BlockPos.ZERO
    private var destination = BlockPos.ZERO
    private var start = 0L
    private var deadline = 0L
    private var repath = 0L

    init {
        setFlags(EnumSet.of(Flag.MOVE))
    }

    fun assign(base: BlockPos, rear: BlockPos, after: Long, until: Long) {
        home = base
        destination = rear
        start = after
        deadline = until
        repath = 0L
    }

    private fun target(level: ServerLevel): WoodenHive? {
        if (level.gameTime >= deadline || !level.hasChunkAt(home)) return null
        val hive = level.getBlockEntity(home) as? WoodenHive ?: return null
        return hive.takeIf { it.colony.expects(bee.uuid) }
    }

    fun reserved() = target(bee.level() as ServerLevel) != null

    override fun canUse(): Boolean {
        val level = bee.level() as ServerLevel
        if (level.gameTime >= deadline) return false
        if (level.gameTime < start && !bee.hasNectar() && level.isBrightOutside && !level.isRaining) {
            // Turn back before a wandering worker reaches the edge of ticking chunks.
            // Latch the return so it won't resume wandering as it crosses back inside.
            if (bee.distanceToSqr(Vec3.atCenterOf(destination)) < 12.0 * 12.0) return false
            start = level.gameTime
        }
        return target(level)?.colony?.canApproach(bee) == true
    }

    override fun requiresUpdateEveryTick() = true

    override fun tick() {
        val level = bee.level() as ServerLevel
        val hive = target(level) ?: return
        val point = Vec3.atCenterOf(destination)
        val distance = bee.distanceToSqr(point)
        if ((distance <= 4.0 || distance <= 36.0 && bee.navigation.isDone) && level.clip(ClipContext(bee.eyePosition, point,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, bee)).type == HitResult.Type.MISS) {
            // Flying navigation can stop short of the entrance. Steer to the landing board for the last stretch.
            bee.navigation.stop()
            if (distance < 0.45) {
                hive.colony.enter(level, bee)
                deadline = 0
            } else bee.moveControl.setWantedPosition(point.x, point.y, point.z, 1.0)
        } else if (level.gameTime >= repath) {
            repath = level.gameTime + 20
            bee.navigation.moveTo(point.x, point.y, point.z, 1.1)
        }
    }

    override fun stop() {
        bee.navigation.stop()
    }
}

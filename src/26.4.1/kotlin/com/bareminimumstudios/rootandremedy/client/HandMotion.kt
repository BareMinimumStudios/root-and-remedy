package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.KettlePour
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.PairedStation
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.bareminimumstudios.rootandremedy.station.TeaKettle
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationView
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack

/** Local visual response is independent of server round trips. Only the server awards strokes. */
class HandMotion {
    var x = 0.14
        private set
    var z = -0.15
        private set
    var turn = 0.0
        private set
    var speed = 0.0
        private set
    var lagX = 0.0
        private set
    var lagZ = 0.0
        private set
    var grip = 0.0
        private set
    var dragging = false
    var targetX = x
        private set
    var targetZ = z
        private set

    fun aim(u: Double, v: Double, radius: Double) {
        val scale = radius / hypot(u, v).coerceAtLeast(radius)
        targetX = u * scale
        targetZ = v * scale
    }

    fun advance(dt: Double, grinding: Boolean) {
        val oldX = x
        val oldZ = z
        val follow = when {
            !dragging -> 1 - exp(-dt * 16)
            grinding -> 1.0
            else -> 1 - exp(-dt * 36)
        }
        x += (targetX - x) * follow
        z += (targetZ - z) * follow
        // Let the grip trail the tip through direction changes and settle as the player lets go.
        val damping = exp(-dt * 12)
        lagX = (lagX + oldX - x) * damping
        lagZ = (lagZ + oldZ - z) * damping
        grip += ((if (dragging) 1.0 else 0.0) - grip) * (1 - damping)
        val arc = atan2(oldX * z - oldZ * x, oldX * x + oldZ * z)
        if (hypot(x, z) > 0.025 && hypot(oldX, oldZ) > 0.025) turn += arc
        val velocity = (hypot(x - oldX, z - oldZ) / dt.coerceAtLeast(0.001)).coerceAtMost(1.0)
        speed += (velocity - speed) * (1 - exp(-dt * 10))
    }

    private var touchTime = 0.0
    private var touchX = 0.0
    private var touchZ = 0.0

    fun touch(across: Double, depth: Double) {
        touchTime = .35
        touchX = across
        touchZ = depth
    }

    // Diegesis animates the worker separately from the block entity. Its local front is -Z,
    // while the block models face +Z. Mirror both horizontal axes before the block rotation.
    fun reach(view: StationView, station: StationInventory, pumping: Boolean, stroke: Float, lift: Float, dt: Double) {
        val node = view.node("working_hand").orElse(null) ?: return
        touchTime = (touchTime - dt).coerceAtLeast(0.0)
        val age = (view.level().gameTime - station.pourAt).toDouble()
        fun grip(x: Double, y: Double, z: Double) {
            node.moveTo((8 - x).toFloat(), y.toFloat(), (8 - z).toFloat(), 0f)
            node.setVisible(true)
        }
        when {
            station is BrewingCauldron && pumping -> BellowsMount.grip(stroke) { a, b, c -> grip(a - 8, b, c - 8) }
            station is BrewingCauldron && dragging -> grip(16 * x, 16.0, 16 * z)
            station is Mortar && dragging -> grip(16 * x * Mortar.SCALE, 12 * Mortar.SCALE, 16 * z * Mortar.SCALE)
            station is TeaKettle && (lift > .01f || age in 0.0..31.0) -> {
                val pour = KettlePour(age, lift, station.pitcher || station.pourKind == "teapot")
                val dx = 8.0 - KettlePour.SPOUT_X
                val dy = 12.5 - KettlePour.SPOUT_Y
                grip(pour.lipX - 8 + dx * cos(pour.angle) - dy * sin(pour.angle),
                    pour.lipY + dx * sin(pour.angle) + dy * cos(pour.angle), 0.0)
            }
            station is DryingRack && touchTime > 0 -> {
                val hook = ((touchX + .5) * 4).toInt().coerceIn(0, 3)
                grip(4.0 * hook - 6, 12.2, .85)
            }
            station is WoodenHive && touchTime > 0 -> {
                val scale = PairedStation.scale(station.blockState)
                grip(0.0, 16.85 * scale + PairedStation.trunkLift(station.blockState), 7.67 * scale)
            }
            station is Alembic && (pumping || age in 0.0..5.0) -> {
                val scale = PairedStation.scale(station.blockState)
                grip(if (scale > 1) 8 + 1.7 * scale.toDouble() else 1.75, 9.8 * scale, 6.4 * scale)
            }
            touchTime > 0 -> grip(16 * touchX, 16 * station.blockState.getShape(view.level(), view.pos())
                .max(Direction.Axis.Y), 16 * touchZ)
            else -> node.setVisible(false)
        }
    }

    private var sampleIn = 0
    private var wasMoving = false

    // Diegesis relays small effects to this station's watchers. Gameplay uses ToolPayload only.
    fun share(view: StationView, stroke: Float, lift: Float, preview: Double, held: ItemStack) {
        if (--sampleIn > 0) return
        sampleIn = 2
        val moving = dragging || abs(stroke) > .01f || lift > .01f || preview > .01
        if (!moving && !wasMoving) return
        wasMoving = moving
        view.shareEffect(gesture, "", CompoundTag().apply {
            putByte("x", (targetX * 320).roundToInt().toByte())
            putByte("z", (targetZ * 320).roundToInt().toByte())
            putBoolean("drag", dragging)
            putByte("pump", (stroke * 100).roundToInt().toByte())
            putByte("lift", (lift * 100).roundToInt().toByte())
            putByte("slide", (preview * 100).roundToInt().toByte())
            putByte("cup", when {
                TeaBlend.teapot(held) -> 1
                held.`is`(PreparationStations.block("mug").asItem()) -> 2
                else -> 0
            }.toByte())
        })
    }

    class Watch {
        val hand = HandMotion()
        var compression = 0f
        var lift = 0f
        var preview = 0.0
        var vessel = "teacup"
        var pumpTarget = 0f
        var liftTarget = 0f
        var slideTarget = 0.0
        var last = -100L
    }

    companion object {
        val gesture = remedyId("tool_motion")
        // Do not retain a level or a station after closing, unloading or changing dimension.
        private val watches = WeakHashMap<StationView, Watch>()

        fun receive(view: StationView, data: CompoundTag) {
            if (!view.isInUse) return
            fun sample(key: String) = data.getByte(key).orElse(0).toInt().coerceIn(-100, 100)
            val watch = watches.getOrPut(view) { Watch() }
            watch.last = view.level().gameTime
            watch.hand.dragging = data.getBoolean("drag").orElse(false)
            val radius = if (view.level().getBlockEntity(view.pos()) is Mortar) 0.20 else 0.26
            watch.hand.aim(sample("x") / 320.0, sample("z") / 320.0, radius)
            watch.pumpTarget = sample("pump") / 100f
            watch.liftTarget = sample("lift").coerceAtLeast(0) / 100f
            watch.slideTarget = sample("slide").coerceAtLeast(0) / 100.0
            watch.vessel = when (sample("cup")) {
                1 -> "teapot"
                2 -> "mug"
                else -> "teacup"
            }
        }

        fun animate(view: StationView, delta: Float) {
            val watch = watches[view] ?: return
            if (!view.isInUse || view.level().gameTime - watch.last !in 0..7) {
                watches.remove(view)
                return
            }
            val dt = delta.coerceIn(0f, .1f)
            watch.hand.advance(dt.toDouble(), false)
            val follow = 1 - exp(-dt * 20)
            watch.compression += (watch.pumpTarget - watch.compression) * follow
            watch.lift += (watch.liftTarget - watch.lift) * follow
            watch.preview += (watch.slideTarget - watch.preview) * follow
        }

        fun remote(station: StationInventory): Watch? = observed(station)?.let { watches[it] }

        fun bellows(station: StationInventory): Float? {
            val view = observed(station) ?: return null
            return watches[view]?.compression ?: 0f
        }

        private fun observed(station: StationInventory): StationView? {
            val view = DiegesisClient.station(station.blockPos).orElse(null) ?: return null
            if (!view.isInUse || view.isFocused || view.level() !== station.level) return null
            return view
        }

        fun of(station: StationInventory): HandMotion? {
            val focus = Minecraft.getInstance().gui.screen() as? StationFocus
            return if (focus?.station === station) focus.hand else remote(station)?.hand
        }
    }
}

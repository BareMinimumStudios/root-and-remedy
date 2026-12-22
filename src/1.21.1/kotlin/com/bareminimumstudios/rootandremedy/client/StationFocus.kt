package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.FocusMotion
import com.bareminimumstudios.rootandremedy.apothecary.Pressure
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.ToolPayload
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket
import net.minecraft.world.InteractionHand
import net.minecraft.world.level.ClipContext
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.minecraft.world.phys.Vec3
import org.lwjgl.glfw.GLFW

/** The camera moves independently. The player stays at the workstation and retains normal reach. */
class StationFocus(val station: StationInventory) : Screen(station.blockState.block.name) {
    private val game = Minecraft.getInstance()
    private val lens = FocusMotion()
    val hand = HandMotion()
    private var pouring = 0.0
    val yaw = if (station is WoodenHive) 197f else 180f
    private val bearing = (yaw - 180) * PI / 180
    val pitch get() = when (station) {
        is WoodenHive -> 21f
        is DryingRack -> 33f
        is Alembic -> 32f
        is Mortar -> 56f
        else -> (53 - 21 * pouring).toFloat()
    }
    private val tilt get() = pitch * PI / 180
    private val elevation get() = when (station) {
        is WoodenHive -> 0.82
        is DryingRack -> 0.62
        is Alembic -> 0.38
        is Mortar -> 0.30
        else -> 0.46 + 0.1 * pouring
    }
    private val framing get() = when (station) {
        is WoodenHive -> 2.93
        is DryingRack -> 1.95
        is Mortar -> 1.62
        is Alembic -> 2.08
        else -> 2.62 + 0.03 * pouring
    }
    private val front get() = if (station is WoodenHive) 0.32 else pouring * 0.35
    private val focus get() = station.blockPos.center.add(0.0, elevation - 0.5, front)
    private val direction get() = Vec3(-sin(bearing) * cos(tilt), sin(tilt), cos(bearing) * cos(tilt))
    private var clearance = 4.0
    private val distance get() = minOf(clearance, framing)
    val eye get() = focus.add(direction.scale(distance))
    private val angle get() = atan(tan(24 * PI / 180) * framing / distance) * 360 / PI
    private val focalLength get() = height / (2 * tan(angle * PI / 360))

    // Move in under low ceilings. Widen the lens by the same ratio to preserve framing and input.
    private fun checkClearance() {
        val level = station.level ?: return
        val player = game.player ?: return
        val origin = focus
        val axis = direction
        val hit = level.clip(ClipContext(origin.add(axis.scale(0.68)), origin.add(axis.scale(framing + 0.12)),
            ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player))
        clearance = if (hit.type == HitResult.Type.MISS) framing else (origin.distanceTo(hit.location) - 0.12).coerceAtLeast(0.56)
    }

    fun advanceCamera(): Float {
        val now = System.nanoTime()
        val dt = ((now - previous) * 1e-9).coerceIn(0.0, 0.1)
        previous = now
        hand.advance(dt)
        if (station is BrewingCauldron) {
            val elapsed = (station.level?.gameTime ?: 0) - station.pourAt
            val target = if (elapsed in 0..33) 1.0 else 0.0
            pouring += (target - pouring) * (1 - exp(-dt * 8))
        }
        checkClearance()
        val depth = lens.advance(if (closing) 0.0 else 1.0, dt)
        return if (game.options.fovEffectScale().get() == 0.0) 1f else depth.toFloat()
    }

    fun fieldOfView(original: Double) = if (game.options.fovEffectScale().get() == 0.0) angle
        else original + (angle - original) * lens.depth
    private var previous = System.nanoTime()
    private var closing = false
    private var hint: Component = Component.empty()
    private var hintTicks = 0
    private var startDrag = false
    private var keyHeld = false
    private val centerX get() = width / 2
    private val centerY get() = height / 2
    private val barX get() = centerX - 90
    private val barY get() = height - 25

    override fun isPauseScreen() = false

    fun showHint(message: Component) {
        hint = message
        hintTicks = 55
    }

    override fun tick() {
        val player = game.player
        if (player == null || !player.isAlive || player.isSpectator || player.hurtTime > 0 ||
            station.isRemoved || station.level !== game.level || !player.canInteractWithBlock(station.blockPos, 0.0) ||
            game.level?.getBlockEntity(station.blockPos) !== station) {
            game.setScreen(null)
            return
        }
        if (hand.dragging && !closing) {
            send(if (startDrag) ToolPayload.START else ToolPayload.MOVE)
            startDrag = false
        }
        if (hintTicks > 0) hintTicks--
        if (closing && lens.depth < 0.06) game.setScreen(null)
    }

    override fun onClose() {
        if (closing || game.options.fovEffectScale().get() == 0.0) super.onClose()
        else closing = true
    }

    override fun keyPressed(key: Int, scan: Int, modifiers: Int): Boolean {
        if (station is BrewingCauldron && station.active && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)) {
            send(if (key == GLFW.GLFW_KEY_UP) ToolPayload.PUMP else ToolPayload.DAMP)
            return true
        }
        if (game.options.keyJump.matches(key, scan)) {
            if (!keyHeld && station.cue >= 0) send(ToolPayload.PRESS)
            keyHeld = true
            return true
        }
        val inventory = game.player?.inventory ?: return false
        for (slot in 0..8) {
            if (game.options.keyHotbarSlots[slot].matches(key, scan)) {
                inventory.selected = slot
                return true
            }
        }
        if (game.options.keyInventory.matches(key, scan)) {
            onClose()
            return true
        }
        return super.keyPressed(key, scan, modifiers)
    }

    override fun keyReleased(key: Int, scan: Int, modifiers: Int): Boolean {
        if (game.options.keyJump.matches(key, scan)) keyHeld = false
        return super.keyReleased(key, scan, modifiers)
    }

    private fun send(action: Int) {
        val payload = ToolPayload(station.blockPos, (hand.targetX * 320).roundToInt(),
            (hand.targetZ * 320).roundToInt(), action)
        game.connection?.send(ServerboundCustomPayloadPacket(payload))
    }

    // Intersect the screen ray with the ingredient surface, compensating for perspective.
    private fun aim(x: Double, y: Double) {
        val dy = (y - centerY) / focalLength
        val surface = if (station is Mortar) 0.232 else 0.59
        val ray = (distance * sin(tilt) + elevation - surface) / (sin(tilt) + dy * cos(tilt))
        val scale = if (station is Mortar) 0.8 else 1.0
        val u = (x - centerX) / focalLength * ray
        val v = front + distance * cos(tilt) - ray * (cos(tilt) - dy * sin(tilt))
        hand.aim(u / scale, v / scale,
            if (station is Mortar) 0.20 else 0.26)
    }

    override fun mouseScrolled(x: Double, y: Double, horizontal: Double, vertical: Double): Boolean {
        game.player?.inventory?.swapPaint(vertical)
        return true
    }

    override fun mouseClicked(x: Double, y: Double, button: Int): Boolean {
        if (closing || button !in 0..1) return false
        if (x >= barX && x < barX + 180 && y >= barY && y < barY + 20) {
            game.player?.inventory?.selected = ((x - barX) / 20).toInt()
            return true
        }
        heatAction(x, y)?.let { action ->
            send(action)
            return true
        }
        val dx = (x - centerX) * distance / focalLength
        val dz = (y - centerY) * distance / focalLength
        if (abs(dx) > 0.81 || abs(dz) > 0.92) return false
        val canDrag = station is Mortar && !station[0].isEmpty ||
            station is BrewingCauldron && station.active && game.player?.mainHandItem?.isEmpty == true
        if (canDrag && !hasShiftDown()) {
            hand.dragging = true
            startDrag = true
            aim(x, y)
        } else {
            use(dx.coerceIn(-0.43, 0.43), dz.coerceIn(-0.24, 0.24), hasShiftDown())
        }
        return true
    }

    override fun mouseReleased(x: Double, y: Double, button: Int): Boolean {
        hand.dragging = false
        return super.mouseReleased(x, y, button)
    }

    override fun mouseDragged(x: Double, y: Double, button: Int, dx: Double, dy: Double): Boolean {
        if (closing || !hand.dragging) return false
        aim(x, y)
        return true
    }

    private fun use(dx: Double, dz: Double, sneak: Boolean) {
        val player = game.player ?: return
        val level = game.level ?: return
        val pos = station.blockPos
        if (station.isRemoved || level.getBlockEntity(pos) !== station || !player.canInteractWithBlock(pos, 0.0)) return
        val top = station.blockState.getShape(level, pos).max(Direction.Axis.Y)
        val reach = if (station is Mortar) dx.coerceIn(-0.34, 0.34) else dx
        val hit = BlockHitResult(Vec3(pos.x + 0.5 + reach, pos.y + top, pos.z + 0.5 + dz), Direction.UP, pos, false)
        val shift = sneak && player.mainHandItem.isEmpty && !player.isShiftKeyDown
        if (shift) player.connection.send(ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.PRESS_SHIFT_KEY))
        try {
            game.gameMode?.useItemOn(player, InteractionHand.MAIN_HAND, hit)
        } finally {
            if (shift) player.connection.send(ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.RELEASE_SHIFT_KEY))
        }
    }

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partial: Float) {
        val player = game.player ?: return
        graphics.pose().pushPose()
        graphics.pose().translate(0f, 0f, 350f)
        val pouringDose = (station.level?.gameTime ?: 0L) - station.pourAt in 0..28
        if (station is BrewingCauldron && station.stageTitle != null && station.actor == player.id) {
            BrewingGuide.draw(graphics, station, partial)
        } else {
            caption(graphics, title, 8, 0xffedc274.toInt())
            val help = when (station) {
                is Mortar -> if (station[0].isEmpty) "load" else "grind"
                is DryingRack -> "rack"
                is WoodenHive -> when {
                    station[0].isEmpty -> "hive"
                    station.dispensing || station[0].has(RemedyComponents.honey) -> null
                    station.fullness == 5 -> "tap"
                    else -> "waiting"
                }
                is Alembic -> if (station.active || pouringDose) null else "still"
                is BrewingCauldron -> when {
                    pouringDose -> null
                    station.bottles > 0 -> "bottle"
                    !station.filled -> "water"
                    station.fuel == 0 -> "need_fuel"
                    station.active -> "brew"
                    else -> "ingredient"
                }
                else -> null
            }
            if (help != null) caption(graphics, Component.translatable("work.rootandremedy.$help"), 21, 0xfff5ebd8.toInt())
        }
        if (station is BrewingCauldron && station.filled && station.bottles == 0) {
            hearth(graphics, station, mouseX, mouseY)
        }
        if (station.actor == player.id) timing(graphics, partial)
        if (station is DryingRack) {
            for (i in 0..3) {
                val x = centerX + ((i - 1.5) * focalLength / (4 * distance)).toInt()
                val y = centerY + (height * 0.16).toInt()
                when {
                    station[i].isEmpty -> graphics.drawCenteredString(font, "+", x, y, 0xffedc274.toInt())
                    station.ready(i) -> {
                        for (step in 0..2) graphics.fill(x - 4 + step, y + 3 + step,
                            x - 2 + step, y + 5 + step, 0xff88f1c5.toInt())
                        for (step in 0..5) graphics.fill(x - 2 + step, y + 5 - step,
                            x + step, y + 7 - step, 0xff88f1c5.toInt())
                    }
                    else -> {
                        val beat = (((station.level?.gameTime ?: 0) / 5 + i) % 3).toInt()
                        for (dot in 0..2) {
                            val left = x - 6 + dot * 5
                            val top = if (dot == beat) y + 1 else y + 3
                            graphics.fill(left, top, left + 3, top + 3,
                                if (dot == beat) 0xffffdf91.toInt() else 0xffac805a.toInt())
                        }
                    }
                }
            }
        }
        val message = when {
            station is DryingRack -> {
                val slot = ((mouseX - centerX) * distance * 4 / focalLength + 2).toInt().coerceIn(0, 3)
                val hovered = abs(mouseX - centerX) < focalLength * 0.5 / distance &&
                    abs(mouseY - centerY) < height * 0.23
                if (hovered && !station[slot].isEmpty) {
                    val state = if (station.ready(slot)) "dry" else "drying"
                    station[slot].hoverName.copy().append(" · ").append(Component.translatable("work.rootandremedy.$state"))
                } else null
            }
            station is WoodenHive && station.dispensing -> Component.translatable("work.rootandremedy.pouring")
            station is WoodenHive && station[0].has(RemedyComponents.honey) -> Component.translatable("work.rootandremedy.jar")
            station is Alembic && station.active && station.actor == player.id -> {
                val ticks = station.target - station.time(station.level?.gameTime ?: 0L, partial)
                when {
                    abs(ticks) <= station.tolerance -> Component.translatable("brew.rootandremedy.now")
                    ticks < 0 -> Component.translatable("brew.rootandremedy.late")
                    else -> Component.literal("${(ticks / 2).roundToInt() / 10f}s")
                }
            }
            station is BrewingCauldron && station.active && station.fuel == 0 ->
                Component.translatable("work.rootandremedy.need_fuel")
            nowShowingResult() -> null
            hintTicks > 0 -> hint
            else -> null
        }
        if (message != null) {
            val compact = height < 300 && pouringDose && when (station) {
                is Alembic -> !station.active
                is BrewingCauldron -> !station.active
                else -> false
            }
            caption(graphics, message, if (compact) 22 else height - 42, 0xfff9f4e7.toInt())
        }
        for (slot in 0..8) {
            val x = barX + slot * 20
            val stack = player.inventory.getItem(slot)
            val selected = slot == player.inventory.selected
            graphics.fill(x, barY, x + 20, barY + 20, if (selected) 0xffedc274.toInt() else 0x881b100a.toInt())
            graphics.fill(x + 1, barY + 1, x + 19, barY + 19, 0xe02c2119.toInt())
            graphics.renderItem(stack, x + 2, barY + 2)
            graphics.renderItemDecorations(font, stack, x + 2, barY + 2)
            if (!stack.isEmpty && mouseX in x until x + 20 && mouseY in barY until barY + 20) {
                graphics.renderTooltip(font, stack, mouseX, mouseY)
            }
        }
        graphics.drawString(font, Component.translatable("work.rootandremedy.exit"), 6, height - 17, 0xffe0cfaf.toInt())
        graphics.pose().popPose()
    }

    private val fireX get() = 11
    private val fireY get() = centerY - 42

    private fun heatAction(x: Double, y: Double): Int? {
        if (station !is BrewingCauldron || !station.filled || station.bottles > 0) return null
        if (x < fireX || x >= fireX + 58) return null
        val dy = y - fireY
        return when {
            dy >= 59 && dy < 83 -> ToolPayload.FUEL
            !station.active -> null
            dy >= 0 && dy < 19 -> ToolPayload.PUMP
            dy >= 35 && dy < 54 -> ToolPayload.DAMP
            else -> null
        }
    }

    private fun hearth(graphics: GuiGraphics, pot: BrewingCauldron, mouseX: Int, mouseY: Int) {
        val x = fireX
        val y = fireY
        val hover = heatAction(mouseX.toDouble(), mouseY.toDouble())
        val remaining = pot.fuelLeft(pot.level?.gameTime ?: 0L)
        fun control(action: Int, dy: Int, key: String, enabled: Boolean) {
            val top = y + dy
            val selected = hover == action && enabled
            val rim = if (selected) 0xffffdc92.toInt() else 0xff9c724b.toInt()
            graphics.fill(x, top, x + 58, top + 18, rim)
            graphics.fill(x + 1, top + 1, x + 57, top + 17, if (selected) 0xff704229.toInt() else 0xff36221b.toInt())
            graphics.fill(x + 2, top + 1, x + 56, top + 2, 0xff795237.toInt())
            graphics.drawCenteredString(font, Component.translatable("work.rootandremedy.$key"), x + 29, top + 5,
                if (enabled) 0xffffeed5.toInt() else 0xffa7907a.toInt())
        }
        if (pot.active) {
            control(ToolPayload.PUMP, 0, "pump", remaining > 0 && pot.fire < 4)
            graphics.fill(x, y + 18, x + 58, y + 35, 0xd3221611.toInt())
            for (i in 0..3) {
                val left = x + 5 + i * 13
                val lit = remaining > 0 && i < pot.fire
                graphics.fill(left, y + 24 - i, left + 9, y + 31, if (lit) 0xffc45a28.toInt() else 0xff604438.toInt())
                if (lit) graphics.fill(left, y + 24 - i, left + 9, y + 27 - i, 0xffffc264.toInt())
            }
            control(ToolPayload.DAMP, 35, "damp", remaining > 0 && pot.fire > 0)
        }
        val spare = remaining <= BrewingCauldron.CAPACITY - BrewingCauldron.COAL_TICKS
        control(ToolPayload.FUEL, 59, "fuel", spare)
        graphics.fill(x, y + 77, x + 58, y + 83, 0xff261913.toInt())
        graphics.fill(x + 1, y + 78, x + 1 + remaining * 56 / BrewingCauldron.CAPACITY, y + 82, 0xfff6a74d.toInt())
        if (hover == ToolPayload.FUEL) {
            graphics.renderTooltip(font, Component.translatable("work.rootandremedy.fuel_tip", (remaining + 19) / 20),
                mouseX, mouseY)
        }
    }

    private fun nowShowingResult(): Boolean =
        (station is Mortar || station is BrewingCauldron) &&
            (station.level?.gameTime ?: 0) - station.judgmentAt in 0..15

    private fun timing(graphics: GuiGraphics, partial: Float) {
        val now = station.level?.gameTime ?: return
        val gold = 0xfff3c367.toInt()
        val mint = 0xff87e4bb.toInt()
        val red = 0xffff9479.toInt()
        val key = game.options.keyJump.translatedKeyMessage
        val cue = station.cue
        val age = now - cue + partial
        val challenge = when {
            station is Mortar && !station[0].isEmpty -> Component.translatable("work.rootandremedy.grind_count",
                station.grind.turns % station.strokesPerStage, station.strokesPerStage, key)
            station is BrewingCauldron && station.active -> Component.translatable("work.rootandremedy.laps",
                station.revolutions % 2, key)
            station is Alembic && station.active && station.target > 0 -> {
                val window = station.tolerance.toFloat()
                val lead = station.target - station.time(now, partial)
                val half = maxOf(window * 3, 50f)
                val ratio = window / half
                track(graphics, (1 - lead / half) / 2, (1 - ratio) / 2, (1 + ratio) / 2, mint)
                val prompt = if (station.collecting) "cut_end" else "cut_start"
                caption(graphics, Component.translatable("work.rootandremedy.$prompt"), 35, mint)
                return
            }
            else -> return
        }
        when {
            cue >= 0 && !Pressure.expired(cue, now) -> {
                val start = Pressure.start(cue)
                val length = Pressure.SWEEP.toFloat()
                val ready = Pressure.hit(cue, now)
                track(graphics, age / length, start / length, (start + Pressure.WIDTH) / length, mint)
                val prompt = if (ready) "press" else "wait"
                caption(graphics, Component.translatable("work.rootandremedy.$prompt", key), 35, if (ready) mint else gold)
            }
            cue >= 0 && age <= 30 -> caption(graphics, Component.translatable("work.rootandremedy.miss"), 35, red)
            now - station.judgmentAt in 0..15 -> {
                val success = station.hitCue
                val result = if (success) "hit" else "miss"
                caption(graphics, Component.translatable("work.rootandremedy.$result"), 35, if (success) mint else red)
            }
            station is Mortar && station.grind.turns >= station.strokesPerStage * 3 ->
                caption(graphics, Component.translatable("grind.rootandremedy.2"), 35, mint)
            else -> caption(graphics, challenge, 35, gold)
        }
    }

    private fun track(graphics: GuiGraphics, progress: Float, start: Float, end: Float, color: Int) {
        val half = minOf(width / 4, 76)
        fun x(value: Float) = centerX - half + (value.coerceIn(0f, 1f) * half * 2).roundToInt()
        val marker = x(progress)
        val left = centerX - half
        val right = centerX + half
        graphics.fill(left - 4, 46, right + 4, 57, 0xff39221a.toInt())
        graphics.fill(left - 2, 47, right + 2, 56, 0xffab7447.toInt())
        graphics.fill(left, 48, right, 55, 0xff4e3224.toInt())
        graphics.fill(left, 50, right, 54, 0xff76503b.toInt())
        graphics.fill(x(start), 48, x(end), 55, 0xff296654.toInt())
        graphics.fill(x(start), 49, x(end), 53, color)
        for (i in 1..9) {
            val tick = left + half * i / 5
            graphics.fill(tick, 54, tick + 1, 56, 0xffffca82.toInt())
        }
        for (cap in listOf(left - 4, right)) {
            graphics.fill(cap, 48, cap + 4, 55, 0xffce9458.toInt())
            graphics.fill(cap + 1, 50, cap + 3, 52, 0xff754734.toInt())
        }
        val inside = progress >= start && progress < end
        graphics.fill(marker - 2, 45, marker + 3, 58, 0xff241508.toInt())
        graphics.fill(marker - 1, 46, marker + 2, 57, if (inside) color else 0xfffff3d7.toInt())
        for (i in 0..3) {
            graphics.fill(marker - i, 46 - i, marker + i + 1, 47 - i, 0xfff8bf63.toInt())
        }
    }

    private fun caption(graphics: GuiGraphics, text: Component, y: Int, color: Int) {
        val length = font.width(text)
        val label = if (length > width - 16) {
            Component.literal(font.plainSubstrByWidth(text.string, width - 16 - font.width("…")) + "…")
        } else text
        val half = font.width(label) / 2 + 5
        val pose = graphics.pose()
        pose.pushPose()
        pose.translate(centerX.toFloat(), y.toFloat(), 0f)
        graphics.fill(-half, -2, half, 10, 0xad140d08.toInt())
        graphics.drawCenteredString(font, label, 0, 0, color)
        pose.popPose()
    }
}

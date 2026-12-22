package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.FocusMotion
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import com.mojang.blaze3d.platform.Lighting
import com.mojang.math.Axis
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3

/** Orthographic working plane. Input uses the same projection and the ordinary block interaction path. */
class StationFocus(private val station: StationInventory) : Screen(station.blockState.block.name) {
    private val game = Minecraft.getInstance()
    private val lens = FocusMotion()
    private val wood = ResourceLocation.withDefaultNamespace("textures/block/spruce_planks.png")
    private var previous = System.nanoTime()
    private var closing = false
    private var hint: Component = Component.empty()
    private var hintTicks = 0
    private var size = 1.0
    private var dragAngle: Double? = null
    private var lastStroke = -100L
    private val centerX get() = width / 2
    private val centerY get() = (height - 10) / 2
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
        if (hintTicks > 0) hintTicks--
        if (closing && lens.depth < 0.06) game.setScreen(null)
    }

    override fun onClose() {
        if (closing || game.options.fovEffectScale().get() == 0.0) super.onClose()
        else closing = true
    }

    override fun keyPressed(key: Int, scan: Int, modifiers: Int): Boolean {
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
        val dx = (x - centerX) / size
        val dz = (y - centerY) / size
        if (abs(dx) > 0.5 || abs(dz) > 0.5) return false
        dragAngle = null
        if (station is Mortar && !station[0].isEmpty && !hasShiftDown()) {
            val angle = atan2(dz, dx)
            dragAngle = angle
            stroke(angle)
        } else {
            use(dx.coerceIn(-0.43, 0.43), dz.coerceIn(-0.24, 0.24), hasShiftDown())
        }
        return true
    }

    override fun mouseReleased(x: Double, y: Double, button: Int): Boolean {
        dragAngle = null
        return super.mouseReleased(x, y, button)
    }

    override fun mouseDragged(x: Double, y: Double, button: Int, dx: Double, dy: Double): Boolean {
        val start = dragAngle ?: return false
        val u = (x - centerX) / size
        val v = (y - centerY) / size
        if (closing || u * u + v * v !in 0.0064..0.25 || station[0].isEmpty) return false
        val angle = atan2(v, u)
        val delta = atan2(sin(angle - start), cos(angle - start))
        if (abs(delta) >= PI * 0.48 && stroke(angle)) dragAngle = angle
        return true
    }

    private fun stroke(angle: Double): Boolean {
        val now = station.level?.gameTime ?: return false
        if (now - lastStroke < 5) return false
        lastStroke = now
        use(0.21 * cos(angle), 0.21 * sin(angle), false)
        return true
    }

    private fun use(dx: Double, dz: Double, sneak: Boolean) {
        val player = game.player ?: return
        val level = game.level ?: return
        val pos = station.blockPos
        if (station.isRemoved || level.getBlockEntity(pos) !== station || !player.canInteractWithBlock(pos, 0.0)) return
        val top = station.blockState.getShape(level, pos).max(Direction.Axis.Y)
        val hit = BlockHitResult(Vec3(pos.x + 0.5 + dx, pos.y + top, pos.z + 0.5 + dz), Direction.UP, pos, false)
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
        val now = System.nanoTime()
        val zoom = lens.advance(if (closing) 0.0 else 1.0, ((now - previous) * 1e-9).coerceIn(0.0, 0.1))
        previous = now
        val scale = 1 - 0.4 * (1 - zoom) * game.options.fovEffectScale().get()
        val extent = (height - 86).coerceAtLeast(90)
        size = minOf(width * 0.86, extent * when (station) {
            is Mortar -> 1.12
            is Alembic -> 1.47
            is DryingRack -> 1.19
            else -> 0.96
        }) * scale
        val tile = (height * 0.62).toInt().coerceAtLeast(48)
        for (x in 0 until width step tile) for (y in 0 until height step tile) {
            graphics.blit(wood, x, y, tile, tile, 0f, 0f, 16, 16, 16, 16)
        }
        graphics.fillGradient(0, 0, width, height, 0x9a170f09.toInt(), 0x46170f09)
        graphics.fillGradient(0, height * 2 / 3, width, height, 0x00110b06, 0xae110b06.toInt())
        val half = (size * (if (station is Mortar) 0.425 else 0.49)).toInt()
        val depth = when (station) {
            is Alembic -> (size * 0.25).toInt()
            is DryingRack -> (size * 0.19).toInt()
            else -> half
        }
        for (i in 1..5) {
            graphics.fill(centerX - half - i, centerY - depth + i, centerX + half + i,
                centerY + depth + i * 2, 0x24100601)
        }
        drawStation(graphics, partial)
        graphics.pose().pushPose()
        graphics.pose().translate(0f, 0f, 350f)
        if (station is BrewingCauldron && station.stageTitle != null && station.actor == player.id) {
            BrewingGuide.draw(graphics, station, partial)
        } else {
            caption(graphics, title, 8, 0xffedc274.toInt())
            val help = when (station) {
                is Mortar -> if (station[0].isEmpty) "load" else "grind"
                is DryingRack -> "rack"
                is WoodenHive -> "hive"
                is Alembic -> "still"
                else -> "brew"
            }
            caption(graphics, Component.translatable("work.rootandremedy.$help"), 21, 0xfff5ebd8.toInt())
        }
        if (station is DryingRack) {
            for (i in 0..3) {
                val x = centerX + ((i - 1.5) * size / 4).toInt()
                val y = centerY + (size * 0.23).toInt()
                val ready = station.ready(i)
                val label = when {
                    station[i].isEmpty -> Component.literal("+")
                    ready -> Component.translatable("work.rootandremedy.dry")
                    else -> Component.translatable("work.rootandremedy.drying")
                }
                graphics.drawCenteredString(font, label, x, y, if (ready) 0xff86eac7.toInt() else 0xffedc274.toInt())
            }
        }
        val message = when {
            station is WoodenHive && station.dispensing -> Component.translatable("work.rootandremedy.pouring")
            station is WoodenHive && station[0].has(RemedyComponents.honey) -> Component.translatable("work.rootandremedy.jar")
            hintTicks > 0 -> hint
            else -> null
        }
        if (message != null) caption(graphics, message, height - 42, 0xfff9f4e7.toInt())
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

    private fun caption(graphics: GuiGraphics, text: Component, y: Int, color: Int) {
        val length = font.width(text)
        val scale = minOf(1f, (width - 16f) / length.coerceAtLeast(1))
        val half = length / 2 + 5
        val pose = graphics.pose()
        pose.pushPose()
        pose.translate(centerX.toFloat(), y.toFloat(), 0f)
        pose.scale(scale, scale, 1f)
        graphics.fill(-half, -2, half, 10, 0xad140d08.toInt())
        graphics.drawCenteredString(font, text, 0, 0, color)
        pose.popPose()
    }

    private fun drawStation(graphics: GuiGraphics, partial: Float) {
        val pose = graphics.pose()
        val buffers = game.renderBuffers().bufferSource()
        val light = LightTexture.FULL_BRIGHT
        val overlay = OverlayTexture.NO_OVERLAY
        graphics.flush()
        pose.pushPose()
        Lighting.setupForFlatItems()
        pose.translate(centerX.toDouble(), centerY + if (station is DryingRack) size * 0.15 else 0.0, 145.0)
        val s = size.toFloat()
        // Lay wall-mounted working faces flat on the bench too.
        when (station) {
            is DryingRack -> pose.scale(s, -s, s)
            is WoodenHive -> pose.scale(-s, -s, -s)
            else -> {
                pose.scale(s, s, -s)
                pose.mulPose(Axis.XP.rotationDegrees(-90f))
            }
        }
        pose.translate(-0.5, -0.5, -0.5)
        game.blockRenderer.renderSingleBlock(station.blockState, pose, buffers, light, overlay)
        game.blockEntityRenderDispatcher.getRenderer(station)?.render(station, partial, pose, buffers, light, overlay)
        pose.popPose()
        graphics.flush()
        Lighting.setupFor3DItems()
    }
}

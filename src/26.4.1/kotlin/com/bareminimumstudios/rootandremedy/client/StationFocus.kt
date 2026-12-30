package com.bareminimumstudios.rootandremedy.client

import net.minecraft.ChatFormatting
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.station.KettleInfusions
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.client.input.KeyEvent
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.BookLayout
import com.bareminimumstudios.rootandremedy.apothecary.BookLayout.Choice
import com.bareminimumstudios.rootandremedy.apothecary.BookLayout.Control
import com.bareminimumstudios.rootandremedy.apothecary.StationSlots
import com.bareminimumstudios.rootandremedy.apothecary.StationHudLayout
import net.minecraft.world.inventory.ContainerInput
import com.bareminimumstudios.rootandremedy.apothecary.Brewing
import com.bareminimumstudios.rootandremedy.apothecary.KettlePour
import com.bareminimumstudios.rootandremedy.apothecary.Pressure
import com.bareminimumstudios.rootandremedy.apothecary.RemedyComponents
import com.bareminimumstudios.rootandremedy.apothecary.Roast
import com.bareminimumstudios.rootandremedy.apothecary.StationMotion
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePage
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.bareminimumstudios.rootandremedy.station.Alembic
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import com.bareminimumstudios.rootandremedy.station.DryingRack
import com.bareminimumstudios.rootandremedy.station.Mortar
import com.bareminimumstudios.rootandremedy.station.PairedStation
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.bareminimumstudios.rootandremedy.station.TeaKettle
import com.bareminimumstudios.rootandremedy.station.ToolPayload
import com.bareminimumstudios.rootandremedy.station.WoodenHive
import kotlin.math.tan
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationView
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import net.minecraft.core.registries.BuiltInRegistries
import java.util.WeakHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientPacketListener
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket
import net.minecraft.world.entity.player.Input
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket
import net.minecraft.resources.Identifier
import net.minecraft.sounds.SoundEvents
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.phys.Vec3
import org.joml.Quaternionf
import org.joml.Vector3f
import org.joml.Vector4f
import com.mojang.blaze3d.platform.InputConstants

/** The camera moves independently. The player stays at the workstation and retains normal reach. */
class StationFocus(val station: StationInventory, val view: StationView) : Screen(station.blockState.block.name) {
    private val game = Minecraft.getInstance()
    val hand = HandMotion()
    private var pouring = 0.0
    private var roastingView = 0.0
    private var pitcherView = 0.0
    var pitcherPreview = 0.0
        private set
    private val expanded = PairedStation.expanded(station.blockState)
    private val facing = if (station is BrewingCauldron) station.facing else PairedStation.facing(station.blockState)
    val yaw = if (station is WoodenHive) 197f + facing.toYRot() else 180f + facing.toYRot()
    private val bearing = (yaw - 180) * PI / 180
    // Keep the camera above the bellows when a bank rises beyond the working space.
    // Sample once per visit so moving blocks cannot jerk the view mid-stroke.
    private val raisedForeground = station is BrewingCauldron && station.level?.let { level ->
        val bank = station.blockPos.relative(facing, 2)
        !level.getBlockState(bank).getCollisionShape(level, bank).isEmpty
    } == true

    val pitch get() = when (station) {
        is WoodenHive -> 21f
        is DryingRack -> 33f
        is Alembic -> 32f
        is TeaKettle -> (40 + 21 * roastingView).toFloat()
        is Mortar -> 56f
        else -> if (raisedForeground) 64f else (37 - 7 * pouring).toFloat()
    }
    private val tilt get() = pitch * PI / 180
    private val elevation get() = when (station) {
        is WoodenHive -> if (expanded) 1.025 else 0.82
        is DryingRack -> 0.62
        is Alembic -> if (expanded) 0.81 else 0.38
        is TeaKettle -> 0.425 + 0.145 * pouring + 0.27 * pitcherView
        is Mortar -> 0.375 * Mortar.SCALE
        else -> if (raisedForeground) 0.58 else 0.58 + 0.04 * pouring
    }
    private val framing get() = when (station) {
        is WoodenHive -> if (expanded) 3.84 else 2.93
        is DryingRack -> 1.95
        is TeaKettle -> 1.95 + 0.25 * pouring + 0.60 * pitcherView - 0.55 * roastingView
        is Mortar -> 2.025 * Mortar.SCALE
        is Alembic -> if (expanded) maxOf(4.35, 3.65 * height / width.coerceAtLeast(1)) else 2.08
        else -> if (raisedForeground) 3.12 else 2.87 - 0.22 * pouring
    }
    private val front get() = when (station) {
        is WoodenHive -> 0.32 * PairedStation.scale(station.blockState)
        is BrewingCauldron -> if (raisedForeground) 0.45 else 0.31 + pouring * 0.04
        else -> 0.0
    }
    private val focus get(): Vec3 {
        val across = if (expanded && station is Alembic) 0.5 else -0.12 * pitcherView
        val side = facing.counterClockWise
        return Vec3.atCenterOf(station.blockPos).add(front * facing.stepX + across * side.stepX, elevation - 0.5,
            front * facing.stepZ + across * side.stepZ)
    }
    private val distance get() = framing
    private val focalLength get() = height / (2 * tan(24 * PI / 180))

    // Match the scene's named shots while the kettle moves between heating and serving.
    private fun updateShot() {
        val shot = when {
            !expanded && (station is WoodenHive || station is Alembic) -> "compact"
            station is TeaKettle -> StationMotion.kettleShot(roastingView, pitcherView, pouring, steadyView)
            raisedForeground -> "overhead"
            station is BrewingCauldron && pouring > 0.1 -> "pour"
            else -> null
        }
        if (view.currentGlance().orElse(null) != shot) {
            if (shot == null) view.glanceBack() else view.glance(shot)
        }
    }

    fun advanceCamera() {
        val now = System.nanoTime()
        val dt = ((now - previous) * 1e-9).coerceIn(0.0, 0.1)
        previous = now
        hand.advance(dt, station is Mortar)
        // Bridge the handoff from a drag to the synchronized pour without lowering the kettle twice.
        releaseHold = (releaseHold - dt).coerceAtLeast(0.0)
        val pouringStart = station is TeaKettle && (station.level?.gameTime ?: 0) - station.pourAt in 0..6
        if (lifting || (releaseHold == 0.0 && !pouringStart)) {
            kettleLift += (liftTarget - kettleLift) * (1 - exp(-dt * 17)).toFloat()
        }
        val depth = DiegesisClient.arrival()
        if (station is BrewingCauldron) {
            val opening = if (steadyView) 1f else depth
            val targetStroke = 1f + (position / 100f - 1f) * opening
            compression += (targetStroke - compression) * (1 - exp(-dt * 28)).toFloat()
        }
        if (station is BrewingCauldron || station is TeaKettle) {
            val elapsed = (station.level?.gameTime ?: 0) - station.pourAt
            val target = if (elapsed in 0..31) 1.0 else kettleLift.toDouble()
            pouring += (target - pouring) * (1 - exp(-dt * 8))
            if (station is TeaKettle) {
                val roasting = if (station.roastTicks >= 0) 1.0 else 0.0
                roastingView += (roasting - roastingView) * (1 - exp(-dt * 6))
                val pitcher = if (elapsed in 0..31) station.pourKind == "jug" || station.pourKind == "teapot"
                    else station.pitcher || game.player?.mainHandItem?.let(TeaBlend::teapot) == true
                // Continue a drag into the server animation. Reverse the same path on cancellation.
                val step = dt * 20 / KettlePour.TRAVEL_TICKS
                pitcherPreview = when {
                    !pitcher || elapsed in 9..31 -> 0.0
                    lifting || releaseHold > 0.0 || (elapsed in 0..8 && pitcherPreview > 0.0) ->
                        (pitcherPreview + step).coerceAtMost(1.0)
                    else -> (pitcherPreview - step).coerceAtLeast(0.0)
                }
                val aim = if (pitcher) target else 0.0
                pitcherView += (aim - pitcherView) * (1 - exp(-dt * 10))
            }
        }
        if (steadyView) {
            pouring = 0.0
            roastingView = 0.0
            pitcherView = if (station is TeaKettle) 1.0 else 0.0
        }
        hand.reach(view, station, gripButton >= 0 || pumpTicks > 0, compression, kettleLift, dt)
        updateShot()
    }

    private var previous = System.nanoTime()
    private val closing get() = !view.isFocused
    private var hint: Component = Component.empty()
    private var hintTicks = 0
    private var startDrag = false
    private var valveY = 0.0
    private val centerX get() = width / 2
    private val centerY get() = height / 2
    private val compactSlots = StationSlots.Compact()
    private val barWidth get() = if (inventoryOpen) 180 else compactSlots.width
    private val barX get() = centerX - barWidth / 2
    private val inventoryTop get() = barY - if (inventoryOpen) 63 else compactSlots.rise
    private fun slotAt(x: Double, y: Double) = if (inventoryOpen) StationSlots.at(x - barX, y - barY, true)
        else compactSlots.hit(x - barX, y - barY)
    private val barY get() = height - 25

    override fun isPauseScreen() = false

    private var brewStatus: Component = Component.empty()

    fun showHint(message: Component) {
        when ((message.contents as? TranslatableContents)?.key) {
            "brew.rootandremedy.status" -> {
                brewStatus = message
                hintTicks = 0
                return
            }
            // These already have feedback on the bowl. Never replay them above the hotbar.
            "mortar.rootandremedy.begin", "work.rootandremedy.hit", "work.rootandremedy.miss",
            "work.rootandremedy.press_herbs", "work.rootandremedy.grind" -> return
        }
        hint = message
        hintTicks = 55
    }

    override fun tick() {
        val player = game.player
        if (closing || player == null || !player.isAlive || player.isSpectator || player.hurtTime > 0 ||
            station.isRemoved || station.level !== game.level || !player.isWithinBlockInteractionRange(station.blockPos, 0.0) ||
            game.level?.getBlockEntity(station.blockPos) !== station) {
            game.gui.setScreen(null)
            return
        }
        if (firstFocus) {
            firstFocus = false
            if (station is DryingRack || !RootAndRemedy.config.rememberStationHelp.get() ||
                visited.getOrPut(player.connection) { mutableSetOf() }
                    .add(BuiltInRegistries.BLOCK.getKey(station.blockState.block).path)) toggleBook()
        }
        if (book && !closing && ++bookTicks % 10 == 0) {
            // Refresh promptly after an inventory or batch change, but leave idle stations quiet.
            val state = when (station) {
                is BrewingCauldron -> listOf(station.fill, station.guideStage, station.bottles, station.guideRecipe)
                is TeaKettle -> listOf(station.servings, station.addedAt, station.finished, station.blend)
                else -> emptyList()
            }
            val inventory = player.inventory.nonEquipmentItems
            if (bookTicks >= 100 || state != bookState || inventory.indices.any {
                    it >= bookInventory.size || !ItemStack.matches(inventory[it], bookInventory[it])
                }) {
                bookState = state
                bookInventory = inventory.map { it.copy() }
                bookTicks = 0
                send(ToolPayload.BOOK, 0)
            }
        }
        if (station is BrewingCauldron && gripButton >= 0 && !closing && abs(position) <= 20 && station.level?.gameTime?.rem(10L) == 0L) {
            send(ToolPayload.BELLOWS, 0)
        }
        keyboardTick()
        if (station is Mortar || station is BrewingCauldron || station is TeaKettle) {
            hand.share(view, if (station is BrewingCauldron) compression else 0f,
                kettleLift, pitcherPreview, player.mainHandItem)
        }
        if (hand.dragging && !closing) {
            send(if (startDrag) ToolPayload.START else ToolPayload.MOVE)
            startDrag = false
        }
        if (hintTicks > 0) hintTicks--
    }

    override fun removed() {
        if (view.isFocused) view.leave()
        super.removed()
    }

    private val steadyView get() = RootAndRemedy.config.reducedStationMotion.get() || game.options.fovEffectScale().get() == 0.0
    private val contrast get() = RootAndRemedy.config.contrastCues.get()
    private var inventoryOpen = false
    private val chest = ItemStack(Items.CHEST)
    private fun inventoryButton(x: Double, y: Double) =
        x >= barX + barWidth + 3 && x < barX + barWidth + 23 && y >= barY && y < barY + 20

    private fun inventoryArea(x: Double, y: Double) = inventoryButton(x, y) ||
        (x >= barX && x < barX + barWidth && y >= inventoryTop && y < barY + 20)

    private fun toggleInventory() {
        if (dragSlot >= 0 || closing) return
        inventoryOpen = !inventoryOpen
        if (inventoryOpen) {
            helpOpen = false
            search = false
        }
    }

    // Use the vanilla menu transaction so multiplayer predicts and validates the same swap.
    private fun equip(slot: Int): Boolean {
        val player = game.player ?: return false
        val mode = game.gameMode ?: return false
        if (slot in 0..8) player.inventory.selectedSlot = slot
        else {
            val menu = player.inventoryMenu
            if (slot !in 9..35 || player.containerMenu !== menu || !menu.carried.isEmpty) return false
            mode.handleContainerInput(menu.containerId, slot, player.inventory.selectedSlot, ContainerInput.SWAP, player)
        }
        player.connection.send(ServerboundSetCarriedItemPacket(player.inventory.selectedSlot))
        return true
    }

    private var dragSlot = -1
    private var carrying = false
    private var bookX = 0
    private var bookY = 0
    private var movingBook = false
    private var dropping = false
    private var pendingStir = false
    private var dragStartX = 0.0
    private var dragStartY = 0.0
    private var book = false
    private var page = 0
    private var details = 0
    private var openedAt = 0L
    private fun toggleBook() {
        search = false
        firstFocus = false
        movingBook = false
        pointerX = -30
        pointerY = -30
        tip = null
        book = !book
        if (book) {
            bookTicks = 0
            turnTime = 0L
            openedAt = System.nanoTime()
            details = 0
            send(ToolPayload.BOOK, 0)
            helpOpen = false
        }
    }
    private var lastSource: List<GuidePage>? = null
    private val descriptionCache = mutableMapOf<GuidePage, List<FormattedCharSequence>>()
    private var lastLevel = -1
    private var lastQuery = ""
    private var cachedPages = emptyList<GuidePage>()
    private val pages: List<GuidePage> get() {
        val source = GuidePayload.pages
        val locks = RootAndRemedy.config.bookLocks.get()
        if (source === lastSource && showLocks == locks && lastLevel == GuidePayload.mastery && query == lastQuery) return cachedPages
        if (source !== lastSource) descriptionCache.clear()
        showLocks = locks
        lastSource = source
        lastLevel = GuidePayload.mastery
        lastQuery = query
        val name = BuiltInRegistries.BLOCK.getKey(station.blockState.block).path
        cachedPages = source.filter {
            val distillable = station is Alembic && it.lines.any { line ->
                (line.contents as? TranslatableContents)?.key == "guide.rootandremedy.cuts"
            }
            BookLayout.shows(name, it.id.path, distillable) && (locks || it.mastery <= lastLevel) &&
                (query.isBlank() || it.stack.hoverName.string.contains(query, true) ||
                    it.inputs.any { input -> !input.isEmpty && input.hoverName.string.contains(query, true) })
        }.sortedBy { it.mastery }
        return cachedPages
    }

    private fun clearSearch() {
        val preview = pages.getOrNull(page)?.id
        search = false
        query = ""
        page = pages.indexOfFirst { it.id == preview }.coerceAtLeast(0)
    }

    private fun choice(entry: GuidePage): Choice {
        if (station !is BrewingCauldron || entry.mastery > GuidePayload.mastery) return Choice.READING
        val selected = station.guideRecipe
        return BookLayout.choice(station.filled, station.active || station.bottles > 0,
            GuidePayload.available[entry.id] == -1,
            selected != null && entry.id.path == "brew/${selected.namespace}/${selected.path}")
    }

    private fun choose() {
        val entry = pages.getOrNull(page) ?: return
        if (choice(entry) != Choice.SELECT) return
        val key = Identifier.tryParse(entry.id.path.removePrefix("brew/").replaceFirst('/', ':')) ?: return
        view.sendAction("tool", ToolPayload(station.blockPos, 0, 0, ToolPayload.SELECT, key).data())
    }

    private fun togglePin() {
        val entry = pages.getOrNull(page) ?: return
        if (entry.mastery <= GuidePayload.mastery) BookMarks.toggle(station, entry.id)
    }

    private val folio by lazy { RecipeBookModel() }
    private var bookScale = 0f
    private var spineX = 0f
    private var spineY = 0f
    private var cameraUnits = 1f
    private var pointerX = -1
    private var pointerY = -1
    private var tip: Component? = null
    private var search = false
    private var query = ""
    private var prior = 0
    private var turnTime = 0L
    private var directionOfTurn = 1
    private companion object {
        val visited = WeakHashMap<ClientPacketListener, MutableSet<String>>()
    }

    private var firstFocus = true
    private var bookTicks = 0
    private var bookInventory = emptyList<ItemStack>()
    private var bookState = emptyList<Any?>()
    private var restore = true
    private var showLocks = false
    private val spread get() = page / 12
    private val sideSign get() = if (station is TeaKettle) 1 else -1
    private val anchor by lazy {
        val reach = when (station) {
            is Mortar -> 0.46
            is TeaKettle -> 0.63
            is Alembic -> if (expanded) 1.35 else 0.71
            is WoodenHive -> if (expanded) 1.24 else 0.97
            is DryingRack -> 0.69
            else -> 0.95
        }
        val side = sideSign * reach * 1.14
        val ahead = reach * 0.31
        focus.add(side * cos(bearing) - ahead * sin(bearing), reach * 0.47,
            side * sin(bearing) + ahead * cos(bearing))
    }

    // Intersect the cursor ray with each inclined leaf, using the same fold as the renderer.
    private fun locate(x: Double, y: Double): Boolean {
        if (!book || bookScale <= 0f) return false
        val px = (x - spineX) / bookScale
        val py = (y - spineY) / bookScale
        val (u, v) = BookLayout.locate(px, py, (x - width / 2.0) / bookScale,
            (y - height / 2.0) / bookScale, cameraUnits.toDouble())
        pointerX = u
        pointerY = v
        return pointerX in -6..185 && pointerY in -12..131
    }

    private fun turning(now: Long) = turnTime != 0L && now - turnTime < BookLayout.TURN_NS &&
        !RootAndRemedy.config.reducedStationMotion.get()

    private fun bookReady(now: Long = System.nanoTime()) = bookScale > 0f &&
        (steadyView || now - openedAt >= BookLayout.OPEN_NS) && !turning(now)

    private fun flip(delta: Int) {
        if (turning(System.nanoTime()) || pages.size <= 12) return
        prior = page
        page = BookLayout.next(page, pages.size, delta)
        directionOfTurn = delta
        turnTime = System.nanoTime()
        details = 0
        game.player?.playSound(SoundEvents.BOOK_PAGE_TURN, 0.45f, 1f)
    }

    fun renderFolio(owner: StationInventory, pose: PoseStack, buffers: StationBuffers, light: Int) {
        if (owner !== station || closing || !book) return
        val now = System.nanoTime()
        val time = if (steadyView) 0f else (now % 60_000_000_000L) / 1e9f
        val wave = sin(time * PI * 0.8).toFloat()
        val point = anchor.add(0.0, wave * 0.012, 0.0)
        val camera = game.gameRenderer.mainCamera()
        val delta = point.subtract(camera.position())
        val view = Vector4f(delta.x.toFloat(), delta.y.toFloat(), delta.z.toFloat(), 1f)
        view.rotate(Quaternionf(camera.rotation()).conjugate())
        val projectionScale = 1f / tan(Math.toRadians(camera.fov.toDouble() * 0.5)).toFloat()
        val depth = -view.z
        bookScale = 0f
        if (depth <= 0.1f) return
        val pixels = height * projectionScale / (2f * depth)
        val size = minOf(0.0042f * when (station) {
            is Mortar -> 0.49f
            is DryingRack, is TeaKettle -> 0.72f
            else -> if (expanded) 1.42f else 1f
        }, width * 0.30f / (200f * pixels), height * 0.43f / (155f * pixels))
        if (size <= 0f) return
        bookScale = pixels * size
        cameraUnits = depth / size
        val margin = 105f * bookScale + 4f
        spineX = (width/2f + pixels * view.x + bookX).coerceIn(margin, width-margin)
        spineY = (height/2f - pixels * view.y + bookY).coerceIn(85*bookScale+4, height-85*bookScale-27)
        // Move the entire folio along the view rays so nearby walls cannot hide a page.
        // Scaling the mesh and offset together preserves projection and page picking.
        val distanceScale = minOf(1f, 0.18f / depth)
        val bookUnit = size * distanceScale
        val offset = Vector3f((spineX-width/2f)/pixels, (height/2f-spineY)/pixels, -depth).mul(distanceScale).rotate(camera.rotation())
        val pos = station.blockPos
        pose.pushPose()
        pose.translate(camera.position().x + offset.x - pos.x, camera.position().y + offset.y - pos.y,
            camera.position().z + offset.z - pos.z)
        pose.rotate(camera.rotation())
        pose.scale(bookUnit, bookUnit, bookUnit)
        val open = if (steadyView) 1f else ((now-openedAt)/BookLayout.OPEN_NS.toFloat()).coerceIn(0f,1f)
        val angle = BookLayout.ANGLE * open * open * (3-2*open)
        folio.render(pose,buffers,light,angle)
        val list = pages
        if (restore && list.isNotEmpty()) {
            val saved = BookMarks.read(station)
            page = list.indexOfFirst { it.id == saved }.coerceAtLeast(0)
            restore = false
        }
        page = page.coerceIn(0,maxOf(0,list.lastIndex))
        tip = null
        val canvas = FolioPages(pose,buffers)
        val tilt = PI.toFloat()/2 - angle
        val t = if (turning(now)) (now-turnTime).toFloat()/BookLayout.TURN_NS else 1f
        val forward = directionOfTurn > 0
        fun sheet(left: Boolean, rotation: Float, index: Int, moving: Boolean) {
            pose.pushPose()
            pose.translate(0f,0f,BookLayout.lift(angle) + if (moving) 4f else 0f)
            pose.rotate(Axis.YP.rotation(rotation))
            pose.translate(if (left) -90f else 0f,60f,0f)
            pose.scale(1f,-1f,1f)
            canvas.paper(left)
            if (left) drawIndex(canvas, list, index, !moving && t >= 1f)
            else drawRecipe(canvas,list.getOrNull(index),!moving && t >= 1f)
            pose.popPose()
        }
        if (open > 0.12f) {
            sheet(true,tilt,if (t<1 && forward) prior else page,false)
            sheet(false,-tilt,if (t<1 && !forward) prior else page,false)
            if (t < 1) {
                val eased = t*t*(3-2*t)
                val rotation = -tilt - 2*angle*(if (forward) eased else 1-eased)
                // Icons are three-dimensional. Draw only the camera-facing side,
                // switching at the actual edge-on angle of this off-centre book.
                val eyeX = (width / 2f - spineX) / bookScale
                val eyeZ = cameraUnits - BookLayout.lift(angle) - 4f
                if (eyeX * sin(rotation) + eyeZ * cos(rotation) > 0)
                    sheet(false,rotation,if (forward) prior else page,true)
                else sheet(true,rotation+PI.toFloat(),if (forward) page else prior,true)
            }
        }
        pose.popPose()
    }

    private fun drawIndex(c: FolioPages, list: List<GuidePage>, index: Int, live: Boolean) {
        val first = index / 12 * 12
        if (search || query.isNotEmpty()) c.text(font.plainSubstrByWidth(query,65) + if (search) "_" else "",44,3)
        val hoveredTile = if (live) BookLayout.tile(pointerX, pointerY) else -1
        for (i in first until minOf(first+12,list.size)) {
            val x = 19 + i%3*24
            val y = 22 + (i-first)/3*22
            val hover = hoveredTile == i - first
            val entry = list[i]
            val locked = entry.mastery > GuidePayload.mastery
            val mask = GuidePayload.available[entry.id]
            val ready = mask != null && entry.inputs.isNotEmpty() && mask == (1 shl entry.inputs.size) - 1
            val tint = when {
                hover -> 0xd5ac58
                locked -> 0xc6b39d
                ready -> 0xb8ce96
                else -> 0xeee1c1
            }
            c.rect(x-10,y-10,20,20,tint)
            c.icon(entry.stack,x,y)
            if (locked) {
                c.rect(x+3,y+1,6,7,0x5b3a26,3f)
                c.rect(x+4,y+2,4,4,0xffd681,3.2f)
                c.rect(x+2,y+5,8,5,0x70472a,3.4f)
            } else if (ready) c.rect(x-9,y+7,18,2,0x396346,3f)
            if (i==index) c.rect(x-10,y-10,20,2,0x875122,3f)
            if (hover) {
                tip = entry.checklist(station, when {
                    locked -> Component.translatable("book.rootandremedy.lock",entry.stack.hoverName,entry.mastery)
                    ready -> Component.translatable("book.rootandremedy.ready",entry.stack.hoverName)
                    mask == -1 -> Component.translatable("book.rootandremedy.batch",entry.stack.hoverName)
                    else -> entry.stack.hoverName
                })
            }
        }
        val total = maxOf(1,(list.size+11)/12)
        c.text("\u25c0",17,103)
        c.text("${index/12+1}/$total",44,103)
        c.text("\u25b6",71,103)
    }

    private var describedBatch = 1

    private fun stepText(step: TranslatableContents, number: Int, batch: Int): Component {
        val args = step.args
        val seconds = args[2].toString().toFloatOrNull()
        val interval = if (seconds == null) args[2] else Brewing.stirTicks((seconds * 20).roundToInt(), batch) / 20f
        val ingredient = if (batch == 1) args[0] else Component.translatable("book.rootandremedy.quantity", batch, args[0])
        if (RootAndRemedy.config.naturalMixing.get()) {
            return Component.translatable("book.rootandremedy.free_step", ingredient, args[1], args[3], number)
        }
        return Component.translatable("book.rootandremedy.step", ingredient, args[1], args[3], interval, number)
    }

    private fun drawRecipe(c: FolioPages, entry: GuidePage?, live: Boolean) {
        val x = pointerX - 90
        c.rect(68,1,7,19,0x9b3329)
        c.icon(ItemStack(Items.BOOK),13,9,12f)
        c.icon(ItemStack(Items.SPYGLASS),29,9,12f)
        val hover = if (live) BookLayout.control(pointerX, pointerY) else null
        when (hover) {
            Control.INDEX -> tip = Component.translatable("book.rootandremedy.index")
            Control.SEARCH -> tip = Component.translatable("book.rootandremedy.search")
            Control.CLOSE -> tip = Component.translatable("book.rootandremedy.close")
            else -> Unit
        }
        if (entry == null) {
            c.text(if (query.isEmpty()) "\u2014" else Component.translatable("book.rootandremedy.empty").string,45,54)
            return
        }
        c.icon(entry.stack,46,20,20f)
        if (live && x in 36..57 && pointerY in 10..31) tip = entry.checklist(station, entry.stack.hoverName)
        font.split(entry.stack.hoverName,76).take(2).forEachIndexed { i, line -> c.line(line,45,33+i*10) }
        if (hover == Control.SELECT && station !is DryingRack &&
            RootAndRemedy.config.recipePreviews.get()) {
            pages.firstOrNull { it.mastery > GuidePayload.mastery }?.let {
                tip = Component.translatable("tip.rootandremedy.next", it.mastery, it.stack.hoverName)
            }
        }
        val vessel = if (entry.mastery <= GuidePayload.mastery || RootAndRemedy.config.preparationChecklist.get())
            entry.collectionTool(station) else null
        if (vessel != null) {
            val tool = vessel.defaultInstance
            c.icon(tool, 62, 9, 10f)
            if (live && x in 57..67 && pointerY in 3..15) tip = Component.translatable("book.rootandremedy.bring", tool.hoverName)
        }
        if (entry.mastery > GuidePayload.mastery) {
            c.text("Lv ${GuidePayload.mastery} / ${entry.mastery}",45,66,0x863d26)
            return
        }
        val batch = if (station is BrewingCauldron && station.bottles == 0) station.fill else 1
        if (batch != describedBatch) {
            descriptionCache.clear()
            describedBatch = batch
        }
        val supply = GuidePayload.available[entry.id]
        val distilling = station is Alembic && entry.id.path.startsWith("brew/")
        val steps = entry.lines.filter {
            val key = (it.contents as? TranslatableContents)?.key
            key == "brew.rootandremedy.step" || key == "guide.rootandremedy.tea"
        }
        val count = if (distilling) 0 else entry.inputs.size
        val pitch = minOf(17,74 / count.coerceAtLeast(1))
        if (!distilling) for ((i, input) in entry.inputs.withIndex()) {
            val at = 45 + (2*i-count+1)*pitch/2
            c.icon(input,at,61,minOf(15,pitch).toFloat())
            if (supply != null && supply >= 0) {
                val present = supply and (1 shl i) != 0
                c.rect(at-5,69,10,1,if (present) 0x396346 else 0xa54530)
            }
            if (live && abs(x-at)<=pitch/2 && pointerY in 53..69) {
                val step = steps.getOrNull(i)?.contents as? TranslatableContents
                tip = when (step?.key) {
                    "brew.rootandremedy.step" -> preparationHint(step, stepText(step, i + 1, batch))
                    "guide.rootandremedy.tea" -> preparationHint(step,
                        Component.translatable("book.rootandremedy.tea", step.args[1], step.args[3], step.args[2]))
                    else -> if (station is TeaKettle && i == 1 && RootAndRemedy.config.supplyDetails.get())
                        StationNotes.label("dry_first", input.hoverName) else input.hoverName
                }
            }
        }
        val lines = descriptionCache.getOrPut(entry) {
            var number = 0
            entry.lines.flatMap { line ->
                val text = line.contents as? TranslatableContents
                if (distilling && text?.key !in setOf("brew.rootandremedy.guide", "guide.rootandremedy.cuts", "tip.rootandremedy.outcome")) return@flatMap emptyList()
                if (station is BrewingCauldron && text?.key == "guide.rootandremedy.cuts") return@flatMap emptyList()
                val summary = when (text?.key) {
                    "brew.rootandremedy.guide" -> Component.translatable(if (distilling) "book.rootandremedy.distill" else "book.rootandremedy.yield", text.args[2])
                    "brew.rootandremedy.step" -> stepText(text, ++number, batch)
                    "book.rootandremedy.bottles" -> Component.translatable("book.rootandremedy.bottles",
                        (text.args[0].toString().toIntOrNull() ?: 1) * batch)
                    "guide.rootandremedy.tea" -> Component.translatable("book.rootandremedy.tea", text.args[1], text.args[3], text.args[2])
                    else -> line
                }
                font.split(summary,76)
            }
        }
        val top = if (count > 0) 72 else 54
        val rows = (103-top)/10
        val start = details.coerceIn(0,maxOf(0,lines.size-rows))
        if (live) details = start
        lines.drop(start).take(rows).forEachIndexed { i, line -> c.line(line,45,top+10*i) }
        if (lines.size > rows) {
            c.text("\u25b2",9,106)
            c.text("\u25bc",82,106)
        }
        if (RootAndRemedy.config.bookBookmarks.get()) {
            val pinned = BookMarks.read(station) == entry.id
            c.rect(16,103,21,14, if (hover == Control.PIN) 0xd5ac58 else if (pinned) 0xb8ce96 else 0xe8d4a9)
            c.text(Component.translatable("book.rootandremedy.pin").string,26,106)
            if (hover == Control.PIN) tip = Component.translatable(
                if (pinned) "book.rootandremedy.unpin_hint" else "book.rootandremedy.pin_hint")
        }
        val action = choice(entry)
        if (action == Choice.READING) {
            c.text("Lv ${entry.mastery}",56,106,0x305625)
            return
        }
        val label = when (action) {
            Choice.WATER -> Component.translatable("book.rootandremedy.water").string
            Choice.BATCH -> Component.translatable("book.rootandremedy.size").string
            Choice.SELECTED -> "\u2713"
            else -> Component.translatable("book.rootandremedy.select").string
        }
        val enabled = action == Choice.SELECT || action == Choice.SELECTED
        c.rect(38,103,37,14, if (enabled) 0xb8ce96 else 0xe8d4a9)
        c.text(label,56,106,if (enabled) 0x305625 else 0x863d26)
        if (hover == Control.SELECT) {
            val hint = when (action) {
                Choice.WATER -> Component.translatable("book.rootandremedy.water_hint")
                Choice.BATCH -> Component.translatable("book.rootandremedy.batch",entry.stack.hoverName)
                Choice.SELECTED -> Component.translatable("book.rootandremedy.selected")
                else -> Component.translatable("book.rootandremedy.confirm")
            }
            tip = tip?.let { hint.append("\n").append(it) } ?: hint
        }
    }

    private fun drawBook(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (!locate(mouseX.toDouble(),mouseY.toDouble())) {
            pointerX = -30
            pointerY = -30
        } else tip?.let {
            if (station !is DryingRack && RootAndRemedy.config.roundedPrompts.get()) {
                StationNotes.hover(g, it, mouseX, mouseY, width, height)
            } else g.setTooltipForNextFrame(font.split(it, minOf(185,width/2)),mouseX,mouseY)
        }
    }

    private var helpOpen = false
    private fun rackOffset(x: Double, y: Double) = StationMotion.rackOffset(
        (x - centerX) / focalLength, (y - centerY) / focalLength, distance, tilt
    )

    private var hook = 0
    private var hoveredHook: Int? = null
    private var selectingHook = false
    private var keyTurn = 0
    private var keyHold = false
    private var keyGrip = false
    private var inner = false
    private var pump = 0
    private var pumpTicks = 0

    private fun keyboardTick() {
        if (closing) return
        if (pumpTicks > 0) {
            pumpTicks--
            if (pumpTicks == 3) {
                position = pump
                send(ToolPayload.BELLOWS, pump)
            } else if (pumpTicks == 0) {
                position = 0
                send(ToolPayload.RELEASE)
            }
        }
        if (!keyGrip) return
        val grinding = station is Mortar
        if ((!keyHold && keyTurn == 0) || (station is Mortar && station[0].isEmpty) ||
            (station is BrewingCauldron && !station.active)) {
            hand.dragging = false
            keyGrip = false
            keyTurn = 0
            keyHold = false
            return
        }
        val radius = (if (grinding) 0.17 else 0.225) * (if (inner) 0.65 else 1.0)
        val lapTicks = Pressure.lapTicks(if (station is BrewingCauldron) station.stirInterval else 0, station.cue >= 0)
        val angle = atan2(hand.targetZ, hand.targetX) + keyTurn * 2 * PI / lapTicks
        hand.aim(cos(angle) * radius, sin(angle) * radius, radius)
    }

    override fun keyReleased(event: KeyEvent): Boolean {
        val key = event.key()
        when (key) {
            InputConstants.KEY_LEFT -> if (keyTurn < 0) keyTurn = 0
            InputConstants.KEY_RIGHT -> if (keyTurn > 0) keyTurn = 0
            InputConstants.KEY_SPACE -> keyHold = false
            else -> return super.keyReleased(event)
        }
        return true
    }

    private fun shortcut(key: Int): Boolean {
        if (closing) return false
        val right = key == InputConstants.KEY_RIGHT
        val horizontal = right || key == InputConstants.KEY_LEFT
        val up = key == InputConstants.KEY_UP
        val vertical = up || key == InputConstants.KEY_DOWN
        when {
            key == InputConstants.KEY_L && station is TeaKettle -> send(ToolPayload.LID, 0)
            key == InputConstants.KEY_H -> {
                if (station !is DryingRack) {
                    if (book) toggleBook()
                    if (inventoryOpen) toggleInventory()
                }
                helpOpen = !helpOpen
            }
            key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER -> {
                val offset = when (station) {
                    is DryingRack -> {
                        if (!selectingHook) {
                            hook = hoveredHook ?: (0..3).singleOrNull { !station[it].isEmpty } ?: hook
                        }
                        selectingHook = true
                        (hook - 1.5) / 4
                    }
                    is TeaKettle -> if (station.finished) -0.4 else 0.0
                    else -> 0.0
                }
                use(offset, 0.0, Minecraft.getInstance().hasShiftDown())
            }
            horizontal && station is DryingRack -> {
                selectingHook = true
                hook = (hook + if (right) 1 else 3) % 4
            }
            vertical && station is Alembic -> send(ToolPayload.COOLING, if (up) 1 else -1)
            key == InputConstants.KEY_F && station is BrewingCauldron -> send(ToolPayload.FUEL)
            station is BrewingCauldron && station.active && (key == InputConstants.KEY_B || key == InputConstants.KEY_N) -> {
                if (pumpTicks == 0 && gripButton < 0) {
                    pump = if (key == InputConstants.KEY_B) 100 else -100
                    pumpTicks = 5
                    send(ToolPayload.BELLOWS, 0)
                }
            }
            station is Mortar && !station[0].isEmpty || station is BrewingCauldron && station.active -> {
                when {
                    vertical -> inner = !up
                    horizontal || key == InputConstants.KEY_SPACE -> {
                        if (horizontal) keyTurn = if (right) 1 else -1
                        else keyHold = true
                        if (!keyGrip) startDrag = true
                        keyGrip = true
                        hand.dragging = true
                    }
                    else -> return false
                }
            }
            else -> return false
        }
        return true
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        val codePoint = event.codepoint().toChar()
        if (!search) return false
        if (!codePoint.isISOControl() && query.length < 32) query += codePoint
        page = 0
        details = 0
        return true
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        val key = event.key()
        if (book && search) {
            when (key) {
                InputConstants.KEY_ESCAPE -> clearSearch()
                InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> search = false
                InputConstants.KEY_BACKSPACE -> { query = query.dropLast(1); page = 0; details = 0 }
            }
            return true
        }
        if (game.options.keyInventory.matches(event)) {
            toggleInventory()
            return true
        }
        if (key == InputConstants.KEY_R || (book && key == InputConstants.KEY_ESCAPE)) {
            toggleBook()
            return true
        }
        if (book && pointerX in -6..185 && pointerY in -12..131 &&
            (key in InputConstants.KEY_RIGHT..InputConstants.KEY_UP || key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER)) {
            if (!bookReady()) return true
            when (key) {
                InputConstants.KEY_UP -> details--
                InputConstants.KEY_DOWN -> details++
                InputConstants.KEY_LEFT -> flip(-1)
                InputConstants.KEY_RIGHT -> flip(1)
                InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> choose()
                else -> return super.keyPressed(event)
            }
            return true
        }
        if (shortcut(key)) return true
        val inventory = game.player?.inventory ?: return false
        for (slot in 0..8) {
            if (game.options.keyHotbarSlots[slot].matches(event)) {
                inventory.selectedSlot = slot
                return true
            }
        }
        return super.keyPressed(event)
    }

    private fun send(action: Int, x: Int = (hand.targetX * 320).roundToInt()) {
        // A hotbar shortcut or scroll and F can occur before the next game-mode tick.
        if (action == ToolPayload.FUEL) {
            val player = game.player ?: return
            player.connection.send(ServerboundSetCarriedItemPacket(player.inventory.selectedSlot))
        }
        val payload = ToolPayload(station.blockPos, x,
            (hand.targetZ * 320).roundToInt(), action)
        view.sendAction("tool", payload.data())
    }

    // Intersect the screen ray with the ingredient surface, compensating for perspective.
    private fun aim(x: Double, y: Double) {
        val dy = (y - centerY) / focalLength
        val surface = if (station is Mortar) 0.29 * Mortar.SCALE else 0.87
        val ray = (distance * sin(tilt) + elevation - surface) / (sin(tilt) + dy * cos(tilt))
        val scale = if (station is Mortar) Mortar.SCALE else 1.0
        val u = (x - centerX) / focalLength * ray
        val v = front + distance * cos(tilt) - ray * (cos(tilt) - dy * sin(tilt))
        hand.aim(u / scale, v / scale,
            if (station is Mortar) 0.20 else 0.26)
    }

    override fun mouseScrolled(x: Double, y: Double, horizontal: Double, vertical: Double): Boolean {
        if (inventoryArea(x,y) && inventoryOpen) return true
        if (locate(x,y)) {
            if (vertical == 0.0 || !bookReady()) return true
            val delta = if (vertical > 0) -1 else 1
            if (pointerX >= 90) details += delta else flip(delta)
            return true
        }
        game.player?.inventory?.let { it.selectedSlot = Math.floorMod(it.selectedSlot - vertical.coerceIn(-1.0, 1.0).toInt(), 9) }
        return true
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val x = event.x()
        val y = event.y()
        val button = event.button()
        if (closing || button !in 0..1) return false
        if (lifting) return true
        if (station !is DryingRack) helpOpen = false
        if (inventoryArea(x, y)) {
            if (dropping) return true
            if (inventoryButton(x, y)) {
                toggleInventory()
                return true
            }
            val slot = slotAt(x, y)
            if (slot < 0) return true
            search = false
            if (slot < 9) {
                if (!equip(slot)) return true
            } else if (button != 0 || game.player?.inventory?.getItem(slot)?.isEmpty != false) return true
            if (button == 0 && game.player?.inventory?.getItem(slot)?.isEmpty == false) dragSlot = slot
            return true
        }
        inventoryOpen = false
        if (locate(x,y)) {
            if (button != 0 || dropping || !bookReady()) return true
            val control = BookLayout.control(pointerX, pointerY)
            if (control != Control.SEARCH) search = false
            when (control) {
                Control.INDEX -> { query = ""; details = 0; page = 0 }
                Control.SEARCH -> if (search) clearSearch() else search = true
                Control.CLOSE -> toggleBook()
                Control.PREVIEW -> {
                    val index = spread * 12 + BookLayout.tile(pointerX, pointerY)
                    if (index in pages.indices && index != page) { page = index; details = 0 }
                }
                Control.PREVIOUS -> flip(-1)
                Control.NEXT -> flip(1)
                Control.UP -> details--
                Control.DOWN -> details++
                Control.PIN -> togglePin()
                Control.SELECT -> choose()
                Control.DRAG -> movingBook = true
            }
            return true
        }
        search = false
        if (station is BrewingCauldron && station.filled && !station.active && station.bottles == 0 &&
            x >= width - 78 && x < width - 5 && y in 7.0..24.0) {
            if (!dropping) send(ToolPayload.BATCH, 0)
            return true
        }
        if (station is TeaKettle && !station.finished && station.roast == null &&
            (button == 1 || (x >= width - 78 && y in 7.0..24.0) || station.running && station.ready)) {
            send(ToolPayload.LID, 0)
            return true
        }
        if (station is Alembic && station.active && button == 1) {
            valveY = y
            gripButton = button
            return true
        }
        if (station is TeaKettle && station.finished && !Minecraft.getInstance().hasShiftDown() &&
            station.canPour(game.player?.mainHandItem ?: return false)) {
            if (near(project(8.0, 12.5, 8.0), x, y, 0.08)) liftButton = button
            else if (near(project(1.8, 8.15, 8.0), x, y, 0.09)) use(-0.4, 0.0, false)
            return true
        }
        if (grab(x, y, button)) return true
        val dx = (x - centerX) * distance / focalLength
        val dz = (y - centerY) * distance / focalLength
        val horizontal = if (expanded) 1.27 else 0.81
        val vertical = if (expanded) 1.5 else 0.92
        if (abs(dx) > horizontal || abs(dz) > vertical) return false
        if (station is DryingRack) {
            val slot = StationMotion.rackHook(rackOffset(x, y))
            use((slot - 1.5) / 4, 0.0, Minecraft.getInstance().hasShiftDown())
            return true
        }
        val canDrag = station is Mortar && !station[0].isEmpty ||
            station is BrewingCauldron && station.active && game.player?.mainHandItem?.isEmpty == true
        if (!canDrag && station is BrewingCauldron && station.active && button == 0 && !Minecraft.getInstance().hasShiftDown() && !dropping) {
            pendingStir = true
            dragStartX = x
            dragStartY = y
            return true
        }
        if (canDrag && !Minecraft.getInstance().hasShiftDown()) {
            keyGrip = false
            keyTurn = 0
            keyHold = false
            toolButton = button
            hand.dragging = true
            startDrag = true
            aim(x, y)
        } else {
            use(dx.coerceIn(-0.43, 0.43), dz.coerceIn(-0.24, 0.24), Minecraft.getInstance().hasShiftDown())
        }
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        val x = event.x()
        val y = event.y()
        val button = event.button()
        movingBook = false
        if (button == 0 && pendingStir) {
            pendingStir = false
            if (!closing) use(0.0, 0.0, false)
            return true
        }
        if (button == 0 && dragSlot >= 0) {
            val slot = dragSlot
            val drag = carrying
            dragSlot = -1
            carrying = false
            if (closing) return true
            if (slot >= 9 && !drag && slotAt(x, y) == slot) {
                if (equip(slot)) inventoryOpen = false
                return true
            }
            if (drag && y < barY && y > 26 && !inventoryArea(x, y) && !locate(x, y)) {
                if (slot >= 9) {
                    if (!equip(slot)) return true
                } else if (game.player?.inventory?.selectedSlot != slot) return true
                inventoryOpen = false
                dropping = true
                try { mouseClicked(event, false) } finally { dropping = false }
                if (gripButton == button || lifting) return mouseReleased(event)
                hand.dragging = false
            }
            return true
        }
        if (button == liftButton) {
            liftButton = -1
            liftTarget = 0f
            if (x < centerX) {
                releaseHold = 0.15
                use(-0.4, 0.0, false)
            }
            return true
        }
        if (button == gripButton) {
            gripButton = -1
            position = 0
            if (station !is Alembic) send(ToolPayload.RELEASE)
            return true
        }
        if (button == toolButton) {
            toolButton = -1
            if (!keyGrip) hand.dragging = false
        }
        return super.mouseReleased(event)
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        val x = event.x()
        val y = event.y()
        val button = event.button()
        if (book && movingBook) {
            val limitX = maxOf(0, width)
            val limitY = maxOf(0, height)
            bookX = (bookX + dx).roundToInt().coerceIn(-limitX, limitX)
            bookY = (bookY + dy).roundToInt().coerceIn(-limitY, limitY)
            return true
        }
        if (pendingStir && button == 0 && !closing) {
            // During the ingredient window a little mouse drift must not turn a click into stirring.
            if (station is BrewingCauldron && station.switchTools(station.level?.gameTime ?: 0L)) return true
            if (abs(x - dragStartX) + abs(y - dragStartY) < 3.0) return true
            pendingStir = false
            keyGrip = false
            startDrag = true
            toolButton = button
            hand.dragging = true
        }
        if (dragSlot >= 0 && button == 0) {
            if (slotAt(x, y) != dragSlot) carrying = true
            return true
        }
        if (closing) return false
        if (lifting) {
            if (button != liftButton) return true
            liftTarget = ((project(8.0, 12.5, 8.0).first - x) * distance / focalLength * 2.2).toFloat().coerceIn(0f, 1f)
            return true
        }
        if (gripButton >= 0 && button == gripButton) {
            if (station is Alembic) {
                val step = maxOf(7.0, height * 0.035)
                if (abs(y - valveY) >= step) {
                    send(ToolPayload.COOLING, if (y < valveY) 1 else -1)
                    valveY = y
                }
            } else stroke(y)
            return true
        }
        if (!hand.dragging) return false
        aim(x, y)
        return true
    }

    override fun mouseMoved(x: Double, y: Double) {
        selectingHook = false
        // Minecraft tracks only the most recently pressed drag button. Resume the held paddle after a right drag.
        if (hand.dragging && gripButton < 0 && !closing) aim(x, y)
    }

    private fun use(dx: Double, dz: Double, sneak: Boolean) {
        val player = game.player ?: return
        val level = game.level ?: return
        val pos = station.blockPos
        if (station.isRemoved || level.getBlockEntity(pos) !== station || !player.isWithinBlockInteractionRange(pos, 0.0)) return
        val reach = if (station is Mortar) dx.coerceIn(-0.42, 0.42) * Mortar.SCALE else dx
        val side = facing.counterClockWise
        val depth = if (station is DryingRack) 0.0 else dz
        hand.touch(reach, depth)
        val offsetX = side.stepX * reach + facing.stepX * depth
        val offsetZ = side.stepZ * reach + facing.stepZ * depth
        if (station is DryingRack) {
            val index = ((0.5 + reach) * 4).toInt().coerceIn(0, 3)
            if (!sneak) player.connection.send(ServerboundSetCarriedItemPacket(player.inventory.selectedSlot))
            val hook = ToolPayload(pos, index, if (sneak) 1 else 0, ToolPayload.HOOK, hookVersion = station.hookVersion(index))
            view.sendAction("tool", hook.data())
            return
        }
        if (sneak && (station is Mortar || station is WoodenHive ||
                station is TeaKettle && station.roast != null)) {
            send(ToolPayload.TAKE, 0)
            return
        }
        // A drag may change slots and use the item before the next game-mode tick.
        player.connection.send(ServerboundSetCarriedItemPacket(player.inventory.selectedSlot))
        val shift = sneak && player.mainHandItem.isEmpty && !player.isShiftKeyDown
        val input = player.lastSentInput
        if (shift) player.connection.send(ServerboundPlayerInputPacket(Input(
            input.forward(), input.backward(), input.left(), input.right(), input.jump(), true, input.sprint()
        )))
        try {
            val x = (offsetX * 200).roundToInt()
            val z = (offsetZ * 200).roundToInt()
            view.sendAction("tool", ToolPayload(pos, x, z, ToolPayload.USE).data())
        } finally {
            if (shift) player.connection.send(ServerboundPlayerInputPacket(input))
        }
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor) {
        val mouseX = graphics.mouseX()
        val mouseY = graphics.mouseY()
        val partial = graphics.partialTicks()
        val player = game.player ?: return
        graphics.pose().pushMatrix()
        if (dragSlot < 0) compactSlots.refresh(width) { !player.inventory.getItem(it).isEmpty }
        val hovered = inventoryButton(mouseX.toDouble(), mouseY.toDouble())
        val pouringDose = (station.level?.gameTime ?: 0L) - station.pourAt in 0..28
        val showHelp = helpOpen && station !is DryingRack && !inventoryOpen && !book && !carrying &&
            !hovered && slotAt(mouseX.toDouble(), mouseY.toDouble()) < 0 && !hand.dragging && gripButton < 0 && !lifting
        val lidButton = showHelp && station is TeaKettle && !station.finished && station.roast == null &&
            (!station.running || station.ready) && !pouringDose
        val layout = StationHudLayout(width, inventoryTop, lidButton ||
            station is BrewingCauldron && station.filled && station.bottles == 0 && !station.active)
        fun header(text: Component, color: Int) {
            val y = layout.header(font.width(text), StationNotes.lineCount(text, width))
            caption(graphics, text, y, color)
        }
        if (station is BrewingCauldron && station.stageTitle != null && station.actor == player.id) {
            if (showHelp) station.stageTitle?.let { header(it, 0xffedc274.toInt()) }
        } else {
            if (station is DryingRack) {
                caption(graphics, title, 8, 0xffedc274.toInt())
            } else if ((showHelp || station is BrewingCauldron) && !book) {
                header(title, 0xffedc274.toInt())
            }
            val help = when (station) {
                is TeaKettle -> if (pouringDose || station.running || station.roast != null && !station.heated) null else "kettle_${station.hint}"
                is Mortar -> if (station[0].isEmpty) "load" else null
                is DryingRack -> "rack"
                is WoodenHive -> when {
                    station.fullness < 5 && !station.open -> "lane"
                    station.fullness < 5 && (!station.hasFlowers || station.shortOnFlowers) -> "flowers"
                    station.fullness < 5 && station.residents == 0 -> "bees"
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
            if (help != null) {
                val action = if (RootAndRemedy.config.actionHints.get() && station is WoodenHive) when (help) {
                    "flowers" -> StationNotes.label("flowers", RootAndRemedy.config.minimumFlowers.get(), RootAndRemedy.config.hiveRadius.get())
                    "lane" -> StationNotes.label(if (RootAndRemedy.config.requireOpenSky.get()) "outdoors" else "flight")
                    "bees" -> if (station.natural) StationNotes.label("colony") else null
                    else -> null
                } else null
                val text = action ?: Component.translatable("work.rootandremedy.$help")
                if (station is DryingRack) caption(graphics, text, 21, 0xfff5ebd8.toInt())
                else header(text, 0xfff5ebd8.toInt())
            }
        }
        val gradeLimit = if (station is BrewingCauldron && !book && !helpOpen && hintTicks == 0)
            StationNotes.limit(station) else null
        if (station is BrewingCauldron && station.filled && station.bottles == 0) {
            hearth(graphics, station, mouseX, mouseY, layout,
                showHelp || hovered || hintTicks > 0 || gradeLimit != null || station.active && station.fuel == 0)
            if (!station.active) {
                StationNotes.background(graphics, width - 78, 7, 73, 17)
                graphics.centeredText(font, Component.translatable("work.rootandremedy.batch", station.fill),
                    width - 42, 11, 0xffffdc98.toInt())
            }
        }
        if (station is WoodenHive) {
            val count = Component.translatable("work.rootandremedy.residents", station.residents, station.capacity)
            if (!book && RootAndRemedy.config.hiveEstimates.get()) {
                val estimate = station.estimate(station.level?.gameTime ?: 0L)
                count.append("  |  ").append(estimate.copy().withColor(if (station.shortOnFlowers) 0xFFB26F else 0x97DC98))
            }
            val countY = maxOf(40, layout.headerBottom + 3)
            StationNotes.background(graphics, 6, countY, font.width(count) + 10, 15)
            graphics.text(font, count, 11, countY + 4, 0xffffdc98.toInt())
        }
        if (station is TeaKettle && !pouringDose) {
            if (!book && station.running && station.ready) {
                val (lx, ly) = project(8.0, 12.5, 8.0)
                BrewingGuide.pointer(graphics, lx.roundToInt(), ly.roundToInt() - 14, 0xff87e4bb.toInt())
            }
            if (lidButton) {
                val label = if (station.open) "close_lid" else "lift_lid"
                StationNotes.background(graphics, width - 78, 7, 73, 17)
                graphics.centeredText(font, Component.translatable("work.rootandremedy.$label"),
                    width - 42, 11, 0xffffdc98.toInt())
            }
            val x = centerX - 52
            val roast = station.roast
            val track = maxOf(46, layout.headerBottom + 20)
            val line = if (roast?.next != null && !station.heated) {
                Component.translatable("work.rootandremedy.no_heat")
            } else if (roast != null) {
                val end = Roast.BURNT.ticks
                graphics.fill(x, track, x + 104, track + 6, 0xff241b17.toInt())
                for (stage in Roast.entries) {
                    val left = x + 1 + 102 * stage.ticks / end
                    val right = x + 1 + 102 * (stage.next?.ticks ?: end) / end
                    if (right > left) graphics.fill(left, track + 1, right - 1, track + 5, stage.tint or (255 shl 24))
                }
                val marker = x + 102 * station.roastTicks / end
                graphics.fill(marker, track - 1, marker + 2, track + 7, -1)
                val next = roast.next
                if (next == null) station[0].hoverName else Component.translatable("roast.rootandremedy.progress",
                    station[0].hoverName, Component.translatable("roast.rootandremedy.${next.item}"),
                    (next.ticks - station.roastTicks + 19) / 20)
            } else if (station.running) {
                val stage = station.steep
                val progress = stage.progress(station.elapsed)
                if (station.infusion != null || RootAndRemedy.config.showKettleTimer.get()) {
                    graphics.fill(x, track, x + 104, track + 5, 0xc0271b16.toInt())
                    graphics.fill(x + 1, track + 1, x + 1 + 102 * progress / stage.bitterAt, track + 4, 0xffdda75e.toInt())
                    graphics.fill(x + 1 + 102 * stage.ticks / stage.bitterAt, track + 1, x + 103, track + 4, 0xff75a882.toInt())
                    val marker = x + 102 * progress / stage.bitterAt
                    graphics.fill(marker, track - 1, marker + 2, track + 6, -1)
                }
                val infusion = station.infusion
                val required = infusion?.let(KettleInfusions::level) ?: 0
                val eligible = infusion != null && station.brewMastery >= required
                val window = infusion?.let(KettleInfusions::window) ?: 0
                val remaining = if (station.ready) stage.bitterAt - progress else stage.ticks - progress
                val tenths = (remaining + 1) / 2
                when {
                    !station.heated && !station.ready -> Component.translatable("work.rootandremedy.no_heat")
                    eligible && station.ready && progress <= stage.ticks + window ->
                        Component.translatable("work.rootandremedy.infuse").withStyle(ChatFormatting.GREEN)
                    eligible && station.ready && RootAndRemedy.config.infusionHints.get() ->
                        Component.translatable("work.rootandremedy.missed_tea").withStyle(ChatFormatting.GOLD)
                    station.ready -> Component.translatable("work.rootandremedy.lift_now", tenths / 10, tenths % 10)
                    infusion != null && !eligible -> Component.translatable("work.rootandremedy.practice", required)
                    stage.temperature(station.elapsed) < stage.degrees -> Component.translatable("work.rootandremedy.warming")
                    else -> Component.translatable("work.rootandremedy.steeping", tenths / 10, tenths % 10)
                }
            } else if (station.finished) Component.translatable("tea.rootandremedy.servings", station.servings)
            else station.ingredientProgress()
                ?: station.infusionPreview(if (carrying) game.player?.inventory?.getItem(dragSlot) else game.player?.mainHandItem)
                ?: station.blend?.let { Component.translatableWithFallback(it.toLanguageKey("tea"), it.path) }
                ?: if (station.servings > 0) Component.translatable("tea.rootandremedy.quantity", station.servings) else null
            if (line != null) header(line, when {
                station.running && station.ready -> if (station.steep.bitterAt - station.steep.progress(station.elapsed) <= 20)
                    0xffff9479.toInt() else 0xff87e4bb.toInt()
                else -> 0xffffd69c.toInt()
            })
            if (lifting) caption(graphics, Component.translatable("work.rootandremedy.kettle_release"), inventoryTop - 18, 0xffffd69c.toInt())
        }
        if (station.actor == player.id || station is Mortar) timing(graphics, partial)
        if (station is DryingRack) {
            for (i in 0..3) {
                val x = centerX + ((i - 1.5) * focalLength / (4 * distance)).toInt()
                val y = centerY + (height * 0.16).toInt()
                when {
                    station[i].isEmpty -> graphics.centeredText(font, "+", x, y, 0xffedc274.toInt())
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
                val across = rackOffset(mouseX.toDouble(), mouseY.toDouble())
                val slot = if (selectingHook) hook else StationMotion.rackHook(across)
                val hovered = abs(across) < 0.5 &&
                    abs(mouseY - centerY) < height * 0.23
                // Enter and the arrow keys should start at the hook shown under the pointer.
                hoveredHook = slot.takeIf { hovered && !selectingHook }
                if (hoveredHook != null) hook = slot
                if ((hovered || selectingHook) && !station[slot].isEmpty) {
                    val state = if (station.ready(slot)) "dry" else "drying"
                    station.teaHint(slot, station.level?.gameTime ?: 0L)
                        ?: station[slot].hoverName.copy().append(" \u00b7 ").append(Component.translatable("work.rootandremedy.$state"))
                } else null
            }
            station is WoodenHive && station.dispensing -> Component.translatable("work.rootandremedy.pouring")
            station is WoodenHive && station[0].has(RemedyComponents.honey) -> Component.translatable("work.rootandremedy.jar")
            station is Alembic && station.active && station.actor == player.id -> null
            station is BrewingCauldron && station.active && station.fuel == 0 ->
                Component.translatable("work.rootandremedy.need_fuel")
            hintTicks > 0 -> hint
            station is BrewingCauldron -> gradeLimit
            station is TeaKettle && !book && !helpOpen && !lifting && !pouringDose && RootAndRemedy.config.actionHints.get() ->
                station.infusionResult()
            else -> null
        }
        var feedbackLines = 0
        val resultPanel = message != null && WorkshopHud.feedback(graphics, message, hintTicks, layout)
        if (message != null && !resultPanel && !hovered && !lifting) {
            val compact = height < 300 && pouringDose && when (station) {
                is Alembic -> !station.active
                is BrewingCauldron -> !station.active
                else -> false
            }
            val tint = when ((message.contents as? TranslatableContents)?.key?.substringAfterLast('.')) {
                "cap", "weak", "missed", "busy", "early", "locked", "changed", "spoiled", "miss" -> 0xffff9381.toInt()
                "selected", "finish", "ready", "fueled" -> 0xff92efbe.toInt()
                "need", "fuel", "choose", "water", "bottles" -> 0xffffd078.toInt()
                else -> 0xfff9f4e7.toInt()
            }
            if (!compact) feedbackLines = StationNotes.lineCount(message, width)
            if (compact) header(message, tint) else caption(graphics, message, inventoryTop - 17, tint)
        }
        if (inventoryOpen) graphics.fill(barX - 2, barY - 65, barX + 182, barY + 22, 0xff211b14.toInt())
        val toggleX = barX + barWidth + 3
        graphics.fill(toggleX, barY, toggleX + 20, barY + 20, if (hovered || inventoryOpen) 0xffedc274.toInt() else 0xff493728.toInt())
        graphics.fill(toggleX + 1, barY + 1, toggleX + 19, barY + 19, 0xff2c2119.toInt())
        graphics.item(chest, toggleX + 2, barY + 2)
        val suggested = if (station is BrewingCauldron && station.active && station.actor == player.id &&
            station.switchTools(station.level?.gameTime ?: 0L)) suggestedSlot(station) else -1
        for (slot in 0..35) {
            val index = if (inventoryOpen) slot else compactSlots.index(slot)
            if (index < 0) continue
            val x = barX + if (inventoryOpen) StationSlots.x(slot) else compactSlots.left(index)
            val y = barY + if (inventoryOpen) StationSlots.y(slot) else compactSlots.top(index)
            val stack = player.inventory.getItem(slot)
            val selected = slot == player.inventory.selectedSlot
            if (slot == suggested && !stack.isEmpty) {
                graphics.fill(x - 1, y - 1, x + 21, y + 21, 0xff87e4bb.toInt())
            }
            graphics.fill(x, y, x + 20, y + 20, if (selected) 0xffedc274.toInt() else 0x881b100a.toInt())
            graphics.fill(x + 1, y + 1, x + 19, y + 19, 0xe02c2119.toInt())
            graphics.item(stack, x + 2, y + 2)
            graphics.itemDecorations(font, stack, x + 2, y + 2)
            if (!carrying && !stack.isEmpty && mouseX in x until x + 20 && mouseY in y until y + 20) {
                graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY)
            }
        }
        val exit = Component.translatable("work.rootandremedy.exit")
        val besideBar = font.width(exit) + 10 < barX
        if (besideBar || (!helpOpen && feedbackLines < 2 && !hovered)) {
            graphics.text(font, exit, 6, if (besideBar) height - 17 else inventoryTop - 30, 0xffe0cfaf.toInt())
        }
        if ((showHelp && !resultPanel) || (station is DryingRack && helpOpen && !inventoryOpen)) {
            val key = when (station) {
                is Mortar -> "mortar"
                is BrewingCauldron -> "pot"
                is Alembic -> "valve"
                is DryingRack -> "rack"
                else -> "use"
            }
            if (station is DryingRack) {
                caption(graphics, Component.translatable("keys.rootandremedy.$key"), height - 94, -1)
                caption(graphics, Component.translatable("keys.rootandremedy.common"), height - 81, -1)
            } else {
                StationNotes.help(graphics, station, key, layout, feedbackLines)
            }
        }
        if (hovered && !carrying) caption(graphics, Component.translatable("work.rootandremedy.inventory",
            game.options.keyInventory.translatedKeyMessage), inventoryTop - 15, -1)
        if (carrying) graphics.item(player.inventory.getItem(dragSlot), mouseX - 8, mouseY - 8)
        if (!carrying && !inventoryArea(mouseX.toDouble(), mouseY.toDouble())) drawBook(graphics, mouseX, mouseY)
        else { pointerX = -30; pointerY = -30 }
        graphics.pose().popMatrix()
    }

    private var liftButton = -1
    private val lifting get() = liftButton >= 0
    private var releaseHold = 0.0
    private var liftTarget = 0f
    var kettleLift = 0f
        private set
    private var toolButton = -1
    private var gripButton = -1
    private var grabY = 0.0
    private var position = 0
    private var sample = 0
    var compression = 1f
        private set

    // Project the grip and the logs with the same camera used to aim the paddle.
    private fun project(x: Double, y: Double, z: Double): Pair<Double, Double> {
        val up = y / 16 - elevation
        val forward = z / 16 - 0.5 - front
        val scale = focalLength / (distance - up * sin(tilt) - forward * cos(tilt))
        return centerX + (x / 16 - 0.5) * scale to centerY + (forward * sin(tilt) - up * cos(tilt)) * scale
    }

    private val handle get() = BellowsMount.grip(compression, ::project)
    private val logs get() = project(8.0, 2.2, 16.0)

    private fun near(point: Pair<Double, Double>, x: Double, y: Double, radius: Double): Boolean =
        abs(x - point.first) < maxOf(10.0, height * radius) &&
            abs(y - point.second) < maxOf(9.0, height * 0.055)

    private fun grab(x: Double, y: Double, button: Int): Boolean {
        val pot = station as? BrewingCauldron ?: return false
        if (!pot.filled || pot.bottles > 0) return false
        if (pot.active && (button == 1 || near(handle, x, y, 0.069))) {
            if (gripButton < 0 && pot.fuel > 0) {
                gripButton = button
                grabY = y
                position = 0
                sample = 0
                send(ToolPayload.BELLOWS, 0)
            }
            return true
        }
        if (near(logs, x, y, 0.083) || abs(x - logs.first) < 25 && y - logs.second in 9.0..23.0) {
            send(ToolPayload.FUEL)
            return true
        }
        return false
    }

    private fun stroke(y: Double) {
        position = ((y - grabY) * 100 / maxOf(12.0, height * 0.072)).roundToInt().coerceIn(-100, 100)
        val zone = when {
            abs(position) <= 20 -> 0
            abs(position) >= 76 -> position
            else -> return
        }
        if (zone != sample && (sample == 0 || zone == 0)) {
            send(ToolPayload.BELLOWS, zone)
            sample = zone
        }
    }

    private fun hearth(graphics: GuiGraphicsExtractor, pot: BrewingCauldron, mouseX: Int, mouseY: Int, layout: StationHudLayout, reserved: Boolean) {
        val x = mouseX.toDouble()
        val y = mouseY.toDouble()
        val remaining = pot.fuelLeft(pot.level?.gameTime ?: 0L)
        val fueling = near(logs, x, y, 0.083)
        val hovering = near(handle, x, y, 0.069)
        if (pot.active) {
            WorkshopHud.heat(graphics, pot, brewStatus, remaining, layout)
            val label = Component.translatable(if (gripButton >= 0 || hovering) "work.rootandremedy.heat"
                else "work.rootandremedy.grab")
            val right = width - font.width(label) - 10
            val row = inventoryTop - 15
            if (!reserved && (hovering || gripButton >= 0)) {
                graphics.fill(right - 4, row - 3, width - 6, row + 11, 0xdf271810.toInt())
                graphics.text(font, label, right, row, 0xffffd394.toInt())
            }
            if (gripButton >= 0 || hovering) {
                val (u, v) = handle
                val gx = u.toInt() + 15
                val gy = v.toInt()
                graphics.fill(gx, gy - 13, gx + 3, gy + 14, 0xe0382319.toInt())
                graphics.fill(gx, gy - 13, gx + 3, gy - 8, 0xff7bd8df.toInt())
                graphics.fill(gx, gy + 9, gx + 3, gy + 14, 0xfff69c4d.toInt())
                val tick = gy + (compression * 11).roundToInt()
                graphics.fill(gx - 2, tick - 1, gx + 5, tick + 2, 0xffffecc2.toInt())
            }
        }
        if (!reserved && gripButton < 0 && (fueling || (!pot.active && remaining == 0))) {
            val (u, v) = logs
            val left = u.toInt()
            val top = minOf(v.toInt() + 12, inventoryTop - 14)
            val label = Component.translatable("work.rootandremedy.fuel")
            val half = font.width(label) / 2 + 4
            graphics.fill(left - half, top - 2, left + half, top + 10, 0xdf271810.toInt())
            graphics.centeredText(font, label, left, top, 0xffffd394.toInt())
        }
    }

    private fun suggestedSlot(pot: BrewingCauldron): Int {
        val args = (brewStatus.contents as? TranslatableContents)?.args ?: return -1
        if (args.getOrNull(7)?.toString()?.toIntOrNull() != pot.guideStage) return -1
        return args.getOrNull(6)?.toString()?.toIntOrNull()?.takeIf { it in 0..35 } ?: -1
    }

    private fun timing(graphics: GuiGraphicsExtractor, partial: Float) {
        val now = station.level?.gameTime ?: return
        val gold = 0xfff3c367.toInt()
        val mint = 0xff87e4bb.toInt()
        val red = 0xffff9479.toInt()
        val cue = station.cue
        val age = now - cue + partial
        val clock = (now % 10000).toDouble() + partial
        val rim = if (station is Mortar) project(8.0, 5.6, 4.0) else project(8.0, 14.4, 2.0)
        val row = (rim.second.roundToInt() - 15).coerceAtLeast(22)
        val feedback = RootAndRemedy.config.practiceFeedback.get()
        if (feedback && station is Mortar && cue < 0 && now - station.motionAt in 0..14 &&
            station.motionAt > station.judgmentAt && station.motionKey.isNotEmpty()) {
            caption(graphics, Component.translatable("work.rootandremedy.${station.motionKey}"), row, red)
            return
        }
        val challenge = when {
            station is Mortar && !station[0].isEmpty -> {
                val grind = station.grind
                val count = station.strokesPerStage
                val (stage, accuracy) = grind.grade(count)
                val name = Component.translatable("grind.rootandremedy.$stage")
                val score = when {
                    grind.turns == 0 -> Component.translatable("work.rootandremedy.grind")
                    RootAndRemedy.config.actionHints.get() -> StationNotes.grind(station)
                    grind.turns < count -> Component.translatable("work.rootandremedy.first_grade")
                    else -> Component.translatable("mortar.rootandremedy.progress", name, accuracy)
                }
                if (cue < 0 && !grind.finished(count) && !hand.dragging) {
                    val sign = if (grind.direction < 0) -1 else 1
                    BrewingGuide.trail(graphics, sign * clock * PI / 14, sign, Mortar.SCALE, gold, ::project)
                }
                if (grind.finished(count) && cue < 0) {
                    caption(graphics, Component.translatable("work.rootandremedy.take_grind", name, accuracy), row, mint)
                    return
                }
                if (cue < 0) {
                    for (i in 0 until count) {
                        val x = centerX + i * 6 - count * 3
                        graphics.fill(x, row + 12, x + 5, row + 16, 0xcc211710.toInt())
                        graphics.fill(x + 1, row + 13, x + 4, row + 15, if (i < grind.turns % count) mint else gold)
                    }
                }
                score
            }
            station is BrewingCauldron && station.active -> {
                val status = brewStatus.contents as? TranslatableContents
                val next = status?.args?.getOrNull(4) as? Component
                val wax = (next?.contents as? TranslatableContents)?.key == "work.rootandremedy.wax"
                val action = when {
                    !station.finalStep -> "add"
                    wax -> "wax"
                    else -> "bottle"
                }
                val item = if (!station.finalStep && station.fill > 1)
                    Component.literal(station.fill.toString() + " x ").append(next ?: Component.empty()) else next
                if (station.switchTools(now) && cue < 0) {
                    val wait = station.stepOpens - now
                    val tenths = (wait + 1) / 2
                    val phase = if (wait > 0) "prepare" else "now"
                    val slot = suggestedSlot(station)
                    val missing = RootAndRemedy.config.actionHints.get() && slot < 0 &&
                        status?.args?.getOrNull(7)?.toString()?.toIntOrNull() == station.guideStage
                    val text = if (missing && !wax && item != null) StationNotes.label("need", item)
                        else Component.translatable("brew.rootandremedy.${phase}_$action", item ?: Component.empty())
                    val late = now > station.stepCloses
                    val color = if (late || missing) red else if (wait > 0) gold else mint
                    val stack = if (slot >= 0) game.player?.inventory?.getItem(slot) else null
                    val (x, y) = project(8.0, 14.0, 7.4)
                    val tip = y.roundToInt() - (if (wait > 0) 15 else 4) + (sin(clock * 0.46) * 2).roundToInt()
                    if (stack != null && !stack.isEmpty) {
                        graphics.item(stack, x.roundToInt() - 8, tip - 19)
                    }
                    BrewingGuide.pointer(graphics, x.roundToInt(), tip, color)
                    val label = if (wait > 0) text.append("  ").append((tenths / 10).toString() + "." + tenths % 10 + "s") else text
                    caption(graphics, label, minOf(row, tip - 34).coerceAtLeast(8), color)
                    return
                }
                val target = status?.args?.getOrNull(2)?.toString()?.toIntOrNull()
                if (target != null && cue < 0 && station.fuel > 0) {
                    val setting = ((target - 35 + 7) / 15).coerceIn(1, 4)
                    if (station.fire != setting) {
                        val key = if (station.fire < setting) "raise_heat" else "lower_heat"
                        val (hx, hy) = handle
                        BrewingGuide.pointer(graphics, hx.roundToInt(), hy.roundToInt() - 15, gold)
                        caption(graphics, Component.translatable("brew.rootandremedy.$key", target), row, gold)
                        return
                    }
                }
                if (now < station.stirFrom) {
                    caption(graphics, Component.translatable("work.rootandremedy.settle"), row, mint)
                    return
                }
                if (cue < 0 && !hand.dragging && station.stirInterval > 0) {
                    val lap = if (station.stirStyle.isEmpty()) (now - station.stirDue + partial).toDouble() / station.stirInterval else clock / 40.0
                    BrewingGuide.trail(graphics, lap * 2 * PI, 1, 1.0, gold, ::project)
                }
                if (station.stirStyle.isNotEmpty() && cue < 0 && now - station.judgmentAt !in 0..7) {
                    val late = now > station.stirDue + station.allowance
                    val action = when {
                        station.stirStyle == "pulse" && now < station.restUntil && station.stirFrom <= station.lastStir -> "rest"
                        now < station.restUntil -> "slow"
                        late -> "resume"
                        else -> station.stirStyle
                    }
                    val lap = feedback && now - station.motionAt in 0..9 && station.motionKey.isNotEmpty() &&
                        station.motionAt >= station.stirFrom && (station.motionKey != "smooth_lap" || now >= station.restUntil)
                    val message = if (lap) Component.translatable("work.rootandremedy.${station.motionKey}")
                        else Component.translatable("mix.rootandremedy.$action")
                    val color = if (late || station.condition < 60 || (lap && station.motionKey != "smooth_lap")) red else if (now < station.restUntil || station.condition < 90) gold else mint
                    if (RootAndRemedy.config.showQualityLimit.get() && !RootAndRemedy.config.qualityReasons.get() && station.qualityLimit < Quality.MASTERWORK.ordinal) {
                        message.append(Component.translatable("mix.rootandremedy.limit",
                            Component.translatable("quality.rootandremedy.${station.qualityLimit}")).withStyle(ChatFormatting.GOLD))
                    } else if (RootAndRemedy.config.showCondition.get() && station.lastStir >= station.stirFrom) {
                        message.append(Component.translatable("mix.rootandremedy.condition", station.condition))
                    }
                    caption(graphics, message, row, color)
                    return
                }
                val feedback = when {
                    now - station.lastStir !in 0..9 -> null
                    station.stirOffset < -5 -> "early_lap"
                    station.stirOffset > 5 -> "late_lap"
                    else -> "good_lap"
                }
                if (feedback != null) Component.translatable("work.rootandremedy.$feedback")
                else {
                    val left = (station.stirDue - now).toInt()
                    val tenths = (left + 1) / 2
                    when {
                        left < -5 -> Component.translatable("brew.rootandremedy.stir_late")
                        left <= 5 -> Component.translatable("brew.rootandremedy.stir_now")
                        else -> Component.translatable("brew.rootandremedy.stir_in", tenths / 10, tenths % 10)
                    }
                }
            }
            station is Alembic && station.active && station.target > 0 -> {
                if (station.reagent == null) cooling(graphics, station)
                val window = station.tolerance.toFloat()
                val lead = (station.target - station.time(now, partial)).let { if (station.reagent == null) it else it.coerceAtLeast(0f) }
                if (abs(lead) <= window) {
                    val scale = PairedStation.scale(station.blockState).toDouble()
                    val (vx, vy) = project(8.0 + 1.7 * scale, 10.4 * scale, 8.0 + 6.4 * scale)
                    BrewingGuide.pointer(graphics, vx.roundToInt(), vy.roundToInt() - 9, mint)
                }
                val half = maxOf(window * 3, 50f)
                val ratio = window / half
                track(graphics, (1 - lead / half) / 2, (1 - ratio) / 2, (1 + ratio) / 2, mint)
                val prompt = when {
                    abs(lead) <= window -> if (station.collecting) "bottle_now" else "open_now"
                    lead < -window -> "cut_late"
                    station.collecting -> "cut_end"
                    else -> "cut_start"
                }
                if (feedback && now - station.motionAt in 0..14 && station.motionKey.isNotEmpty() && lead > window) {
                    caption(graphics, Component.translatable("work.rootandremedy.${station.motionKey}"), 28,
                        if (station.motionKey == "clean_cut") mint else red)
                    return
                }
                caption(graphics, Component.translatable("work.rootandremedy.$prompt"), 28,
                    if (lead < -window) red else if (lead > window) gold else mint)
                return
            }
            else -> return
        }
        when {
            cue >= 0 && !Pressure.expired(cue, now, station.pressureGrace) -> {
                val grinding = station is Mortar
                val scale = if (grinding) Mortar.SCALE else 1.0
                val radius = Pressure.radius(cue, grinding) * scale * 16
                val angle = Pressure.angle(cue)
                val (x, y) = project(8 + cos(angle) * radius, (if (grinding) 0.29 * scale else 0.87) * 16,
                    8 + sin(angle) * radius)
                val aimX = (hand.targetX * 320).roundToInt() / 320.0
                val aimZ = (hand.targetZ * 320).roundToInt() / 320.0
                val inside = hand.dragging && Pressure.inside(cue, grinding, aimX, aimZ)
                val ready = Pressure.hit(cue, now, station.pressureGrace)
                val color = if (!ready) 0xffdbd3c6.toInt() else if (contrast) -1 else if (inside) mint else gold
                val cx = x.roundToInt()
                val cy = y.roundToInt()
                val tolerance = Pressure.tolerance(grinding) * scale
                val edge = project(8 + cos(angle) * radius + tolerance * 16,
                    (if (grinding) 0.29 * scale else 0.87) * 16, 8 + sin(angle) * radius)
                val r = (edge.first - x).roundToInt().coerceAtLeast(5)
                // Project the same bowl-space boundary used for scoring, including camera tilt.
                val dark = 0xff241508.toInt()
                val segments = maxOf(32, r * 8)
                for (i in 0 until segments) {
                    val theta = i * 2 * PI / segments
                    val point = project(8 + cos(angle) * radius + cos(theta) * tolerance * 16,
                        (if (grinding) 0.29 * scale else 0.87) * 16,
                        8 + sin(angle) * radius + sin(theta) * tolerance * 16)
                    val px = point.first.roundToInt()
                    val py = point.second.roundToInt()
                    graphics.fill(px-1, py-1, px+1, py+1, color)
                }
                if (hand.dragging) {
                    val tip = project(8 + aimX * scale * 16, (if (grinding) 0.29 * scale else 0.87) * 16,
                        8 + aimZ * scale * 16)
                    val tx = tip.first.roundToInt()
                    val ty = tip.second.roundToInt()
                    graphics.fill(tx-2, ty-2, tx+3, ty+3, dark)
                    graphics.fill(tx-1, ty-1, tx+2, ty+2, -1)
                }
                val duration = Pressure.start(cue) + Pressure.WIDTH + station.pressureGrace
                val remaining = ((duration - age) / duration).coerceIn(0f, 1f)
                graphics.fill(cx-r-1, cy+r+3, cx+r+2, cy+r+7, dark)
                graphics.fill(cx-r, cy+r+4, cx-r+((2*r+1)*remaining).roundToInt(), cy+r+6, color)
                val prompt = if (inside && !ready && !contrast) "steady" else if (inside) "hold" else if (grinding) "press_herbs" else "skim"
                caption(graphics, Component.translatable("work.rootandremedy.$prompt"), row, color)
            }
            cue >= 0 -> caption(graphics, Component.translatable("work.rootandremedy.miss"), row, red)
            now - station.judgmentAt in 0..7 && (station !is Mortar || station.lastStroke <= station.judgmentAt) -> {
                val success = station.hitCue
                val result = if (success) "hit" else if (feedback) station.cueReason else "miss"
                caption(graphics, Component.translatable("work.rootandremedy.$result"), row, if (success) mint else red)
            }
            station is Mortar && !hand.dragging && station.grind.turns > 0 && station.grind.turns % station.strokesPerStage == 0 ->
                caption(graphics, Component.translatable("work.rootandremedy.take_grind",
                    Component.translatable("grind.rootandremedy.${station.grind.grade(station.strokesPerStage).first}"),
                    station.grind.grade(station.strokesPerStage).second), row, mint)
            hand.dragging && hand.targetX * hand.targetX + hand.targetZ * hand.targetZ <
                (if (station is Mortar) 0.003 else 0.009) ->
                caption(graphics, Component.translatable("work.rootandremedy.rim"), row, red)
            station is BrewingCauldron && now - station.lastStir in 0..9 ->
                caption(graphics, challenge, row, if (abs(station.stirOffset) <= 5) mint else red)
            station is BrewingCauldron && now - station.stirDue in -5..5 -> caption(graphics, challenge, row, mint)
            else -> caption(graphics, challenge, row, gold)
        }
    }

    private fun cooling(graphics: GuiGraphicsExtractor, still: Alembic) {
        val x = width - 40
        val y = minOf(height / 2, inventoryTop - 80)
        val matched = still.cooling == still.coolingTarget
        val color = if (matched) 0xff87e4bb.toInt() else 0xffffc570.toInt()
        StationNotes.background(graphics, x - 34, y - 43, 68, 88)
        graphics.centeredText(font, Component.translatable("work.rootandremedy.cooling"), x, y - 39, color)
        for (i in 1..5) {
            val row = y + (3 - i) * 10
            if (i == still.coolingTarget) graphics.fill(x - 17, row - 4, x + 17, row + 4, 0xff65cba6.toInt())
            graphics.fill(x - 14, row - 2, x + 14, row + 2, if (i <= still.cooling) 0xff599fd0.toInt() else 0xff62483f.toInt())
            if (i == still.cooling) {
                graphics.fill(x - 21, row - 2, x - 12, row + 2, -1)
                graphics.fill(x + 12, row - 2, x + 21, row + 2, -1)
            }
        }
        graphics.centeredText(font, Component.translatable("work.rootandremedy.valve",
            still.cooling, still.coolingTarget), x, y + 30, color)
    }

    private fun track(graphics: GuiGraphicsExtractor, progress: Float, start: Float, end: Float, color: Int) {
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
        // Bracket the target so its limits remain readable without relying on colour.
        for (edge in listOf(x(start), x(end))) {
            graphics.fill(edge - 1, 47, edge + 1, 56, 0xfffff3d7.toInt())
        }
        val inside = progress >= start && progress < end
        graphics.fill(marker - 2, 45, marker + 3, 58, 0xff241508.toInt())
        graphics.fill(marker - 1, 46, marker + 2, 57, if (inside) color else 0xfffff3d7.toInt())
        for (i in 0..3) {
            graphics.fill(marker - i, 46 - i, marker + i + 1, 47 - i, 0xfff8bf63.toInt())
        }
    }

    private fun caption(graphics: GuiGraphicsExtractor, text: Component, y: Int, color: Int) {
        if (station !is DryingRack && RootAndRemedy.config.roundedPrompts.get()) {
            StationNotes.caption(graphics, text, y, color, width, if (y < inventoryTop) inventoryTop - 3 else height)
            return
        }
        val length = font.width(text)
        val label = if (length > width - 16) {
            Component.literal(font.plainSubstrByWidth(text.string, width - 16 - font.width("\u2026")) + "\u2026")
        } else text
        val half = font.width(label) / 2 + 5
        val pose = graphics.pose()
        pose.pushMatrix()
        pose.translate(centerX.toFloat(), y.toFloat())
        graphics.fill(-half, -2, half, 10, if (contrast) 0xff080808.toInt() else 0xd4140d08.toInt())
        graphics.centeredText(font, label, 0, 0, if (contrast) -1 else color)
        pose.popMatrix()
    }
}

internal typealias NoteGraphics = GuiGraphicsExtractor

internal fun NoteGraphics.noteLine(text: FormattedCharSequence, x: Int, y: Int, color: Int) {
    this.text(Minecraft.getInstance().font, text, x, y, color)
}

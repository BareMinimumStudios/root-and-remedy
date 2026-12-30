package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.apothecary.StationHudLayout
import com.bareminimumstudios.rootandremedy.station.*
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component

/** Pixel-stepped edges use disjoint strips so translucent corners never darken twice. */
internal object StationNotes {
    private val font get() = Minecraft.getInstance().font
    private val config get() = RootAndRemedy.config
    private val ink get() = if (config.contrastCues.get()) 0xff080808.toInt() else 0xf013251f.toInt()
    private val cream = 0xfff5ebd8.toInt()
    private val gold = 0xfff2c875.toInt()
    private val sage = 0xffa6d6af.toInt()

    fun background(g: NoteGraphics, x: Int, y: Int, w: Int, h: Int, color: Int = ink) {
        if (!config.roundedPrompts.get() || w < 8 || h < 8) {
            g.fill(x, y, x + w, y + h, color)
            return
        }
        g.fill(x + 3, y, x + w - 3, y + 1, color)
        g.fill(x + 1, y + 1, x + w - 1, y + 3, color)
        g.fill(x, y + 3, x + w, y + h - 3, color)
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color)
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, color)
    }

    fun lineCount(text: Component, width: Int) =
        if (config.roundedPrompts.get() && font.width(text) > width - 32)
            font.split(text, (width - 32).coerceAtLeast(60)).size.coerceAtLeast(1) else 1

    fun caption(g: NoteGraphics, text: Component, y: Int, color: Int, width: Int, height: Int) {
        val lines = font.split(text, (width - 32).coerceAtLeast(60))
        val w = (lines.maxOfOrNull { font.width(it) } ?: return) + 16
        val h = lines.size * 10 + 4
        val top = (y - 2).coerceIn(0, (height - h).coerceAtLeast(0))
        background(g, (width - w) / 2, top, w, h)
        lines.forEachIndexed { i, line ->
            g.noteLine(line, (width - font.width(line)) / 2, top + 3 + 10 * i, if (config.contrastCues.get()) -1 else color)
        }
    }

    fun hover(g: NoteGraphics, text: Component, x: Int, y: Int, width: Int, height: Int) {
        val room = maxOf(x, width - x) - 31
        val lines = font.split(text, room.coerceIn(84, 216))
        val w = (lines.maxOfOrNull { font.width(it) } ?: return) + 16
        val h = lines.size * 10 + 10
        val left = (if (x + w + 14 <= width) x + 11 else x - w - 11).coerceIn(2, maxOf(2, width - w - 2))
        val top = (y - 10).coerceIn(2, maxOf(2, height - h - 2))
        background(g, left, top, w, h, 0xff56745a.toInt())
        background(g, left + 1, top + 1, w - 2, h - 2, 0xff11221c.toInt())
        lines.forEachIndexed { i, line -> g.noteLine(line, left + 8, top + 6 + i * 10, if (i == 0) gold else cream) }
    }

    fun label(key: String, vararg args: Any) = Component.translatable("note.rootandremedy.$key", *args)

    fun help(g: NoteGraphics, station: StationInventory, controls: String, layout: StationHudLayout, feedbackLines: Int) {
        val action = when (station) {
            is Mortar -> if (station[0].isEmpty) "mortar" else "grind"
            is TeaKettle -> when {
                station.roast != null -> "roast"
                station.finished -> if (station.pitcher) "pitcher" else "serve"
                station.running -> "lift"
                else -> "kettle"
            }
            is BrewingCauldron -> when {
                station.bottles > 0 -> "bottles"
                !station.filled -> "cauldron"
                !station.active && station.fuel == 0 -> "fuel"
                !station.active -> "recipe"
                station.finalStep -> "finish"
                else -> "mix"
            }
            is WoodenHive -> when {
                station.fullness == 5 -> "tap"
                !station.open -> if (config.requireOpenSky.get()) "lane" else "clear"
                station.natural -> "bees"
                else -> "forage"
            }
            is Alembic -> if (station.collecting) "collect" else if (station.active) "open" else "still"
            else -> return
        }
        val leftGauge = station is BrewingCauldron && station.active
        val rightGauge = station is Alembic && station.active
        val max = (layout.width - if (leftGauge || rightGauge) 100 else 36).coerceIn(112, 240)
        val lines = buildList {
            fun addLine(text: Component, tint: Int) {
                for (line in font.split(text, max)) add(line to tint)
            }
            if (config.stationNotes.get()) addLine(label("help.$action"), cream)
            if (config.stationNotes.get() && station is BrewingCauldron && station.active && config.showQualityLimit.get()) {
                addLine(limit(station) ?: label("ceiling",
                    Component.translatable("quality.rootandremedy.${station.qualityLimit}")), gold)
            }
            addLine(label("controls.$controls"), sage)
            addLine(label("controls.common"), gold)
        }
        val w = lines.maxOf { font.width(it.first) } + 16
        val h = lines.size * 10 + 10
        val x = layout.helpLeft(w, leftGauge, rightGauge)
        val y = (layout.helpBottom(feedbackLines) - h).coerceAtLeast(4)
        background(g, x, y, w, h)
        lines.forEachIndexed { i, (line, color) -> g.noteLine(line, x + 8, y + 6 + 10 * i, color) }
    }

    fun limit(pot: BrewingCauldron): Component? {
        if (!config.showQualityLimit.get() || !config.qualityReasons.get() || !pot.active) return null
        val grade = Quality.entries.getOrNull(pot.qualityLimit) ?: return null
        if (grade == Quality.MASTERWORK) return null
        val reason = pot.limitReason.ifEmpty { "unknown" }
        return label("cap", Component.translatable("quality.rootandremedy.${grade.ordinal}"), label("reason.$reason"))
    }

    fun grind(mortar: Mortar): Component {
        val grind = mortar.grind
        val count = mortar.strokesPerStage.coerceIn(2, 12)
        val next = (grind.turns / count).coerceAtMost(2)
        val target = Component.translatable("grind.rootandremedy.$next")
        val progress = label("progress", grind.turns % count, count, target)
        if (next == 0) return progress
        val (stage, accuracy) = grind.grade(count)
        return Component.translatable("mortar.rootandremedy.progress",
            Component.translatable("grind.rootandremedy.$stage"), accuracy).append("  ").append(progress)
    }
}

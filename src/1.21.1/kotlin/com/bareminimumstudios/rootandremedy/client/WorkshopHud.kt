package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.apothecary.Quality
import com.bareminimumstudios.rootandremedy.station.BrewingCauldron
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents

/** Read the structured arguments from the existing action bar, preserving localized item and quality names. */
internal object WorkshopHud {
    private val font get() = Minecraft.getInstance().font
    private val gold = 0xffffd38a.toInt()
    private val mint = 0xff95edc0.toInt()
    private val cream = 0xfffff1d8.toInt()
    private val ember = 0xffff9653.toInt()
    private val ink = 0xff241914.toInt()

    private fun TranslatableContents.label(index: Int): Component {
        val value = args[index]
        return value as? Component ?: Component.literal(value.toString())
    }

    private fun panel(g: GuiGraphics, x: Int, y: Int, w: Int, h: Int) {
        g.fill(x, y + 1, x + w, y + h - 1, ink)
        g.fill(x + 1, y, x + w - 1, y + h, 0xffb67e4d.toInt())
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xfa30211b.toInt())
        g.fill(x + 3, y + 2, x + w - 3, y + 3, 0xff70452b.toInt())
    }

    fun heat(g: GuiGraphics, pot: BrewingCauldron, hint: Component, fuel: Int) {
        val state = hint.contents as? TranslatableContents
        val active = state?.key == "brew.rootandremedy.status" && state.args.size == 6
        val y = (g.guiHeight() - 114) / 2
        val x = 8
        panel(g, x, y, 65, 114)
        val actual = if (active) state!!.label(1).string.toIntOrNull() else null
        val target = if (active) state!!.label(2).string.toIntOrNull() else null
        fun level(c: Int) = y + 73 - (c - 20).coerceIn(0, 85) * 60 / 85
        val tint = when {
            actual == null || target == null -> cream
            actual > target + 4 -> ember
            actual < target - 4 -> 0xff9bccea.toInt()
            else -> mint
        }
        g.fill(x + 8, y + 9, x + 17, y + 77, 0xff976641.toInt())
        g.fill(x + 9, y + 10, x + 16, y + 76, ink)
        if (target != null) {
            val mark = level(target)
            g.fill(x + 6, mark - 2, x + 19, mark + 3, mint)
            g.fill(x + 9, mark - 2, x + 16, mark + 3, 0xff42785b.toInt())
        }
        g.fill(x + 11, level(actual ?: 20), x + 14, y + 78, ember)
        g.fill(x + 8, y + 74, x + 17, y + 81, ember)
        for (i in 0..5) g.fill(x + 17, y + 13 + 12 * i, x + 20, y + 14 + 12 * i, gold)
        val center = x + 41
        g.drawCenteredString(font, (actual?.toString() ?: "–") + " °C", center, y + 15, tint)
        g.drawCenteredString(font, Component.translatable("work.rootandremedy.target"), center, y + 34, gold)
        g.drawCenteredString(font, (target?.toString() ?: "–") + " °C", center, y + 46, mint)
        for (i in 0..3) {
            val left = x + 25 + i * 9
            g.fill(left, y + 70 - i * 3, left + 6, y + 79, if (pot.burning && i < pot.fire) ember else 0xff604434.toInt())
        }
        g.fill(x + 6, y + 86, x + 59, y + 87, 0xff885536.toInt())
        g.drawCenteredString(font, Component.translatable("work.rootandremedy.reserve", (fuel + 19) / 20),
            x + 32, y + 91, cream)
        g.fill(x + 7, y + 103, x + 58, y + 107, ink)
        g.fill(x + 7, y + 103, x + 7 + fuel * 51 / BrewingCauldron.CAPACITY, y + 107, gold)
    }

    fun feedback(g: GuiGraphics, message: Component, ticks: Int, inventoryTop: Int): Boolean {
        val info = message.contents as? TranslatableContents ?: return false
        val center = g.guiWidth() / 2
        val y = inventoryTop - 20
        if (info.key == "brew.rootandremedy.status" && info.args.size == 6) {
            val next = info.label(4)
            val whenDue = info.label(5)
            val ready = (whenDue.contents as? TranslatableContents)?.key == "brew.rootandremedy.now"
            if (g.guiHeight() < 300) {
                val mid = g.guiWidth() - 51
                val top = g.guiHeight() / 2 - 32
                panel(g, mid - 44, top, 88, 38)
                g.drawCenteredString(font, font.plainSubstrByWidth(next.string, 78), mid, top + 7, cream)
                g.drawCenteredString(font, whenDue, mid, top + 22, if (ready) mint else gold)
                return true
            }
            val half = minOf(center - 4, (font.width(next) + font.width(whenDue)) / 2 + 13)
            panel(g, center - half, y - 5, half * 2, 19)
            g.drawString(font, font.plainSubstrByWidth(next.string, 2 * half - font.width(whenDue) - 22),
                center - half + 7, y + 1, cream)
            g.drawString(font, whenDue, center + half - font.width(whenDue) - 7, y + 1, if (ready) mint else gold)
            return true
        }
        if (info.key != "brew.rootandremedy.finish" || info.args.size != 4) return false
        val grade = info.label(0)
        val accuracy = info.label(1).string.toIntOrNull()?.coerceIn(0, 100) ?: return false
        val xp = info.label(2).string.toIntOrNull() ?: 0
        val left = info.label(3).string.toIntOrNull() ?: 0
        val x = 7
        val top = g.guiHeight() / 2 - 35 - (ticks - 50).coerceAtLeast(0)
        val width = maxOf(80, font.width(grade) + 18)
        val mid = x + width / 2
        val rank = (grade.contents as? TranslatableContents)?.key?.substringAfterLast('.')?.toIntOrNull() ?: 0
        val accent = when {
            rank >= Quality.SUPERIOR.ordinal -> gold
            rank >= Quality.STANDARD.ordinal -> mint
            else -> ember
        }
        val lines = (if (xp > 0) 1 else 0) + (if (left > 0) 1 else 0)
        panel(g, x, top, width, 51 + lines * 12)
        g.drawCenteredString(font, grade, mid, top + 8, accent)
        g.fill(x + 7, top + 21, x + width - 7, top + 26, ink)
        val fill = accuracy * (width - 14) / 100
        g.fill(x + 7, top + 21, x + 7 + fill, top + 26, accent)
        for (i in 1..4) {
            val tick = x + 7 + (width - 14) * i / 5
            g.fill(tick, top + 21, tick + 1, top + 26, ink)
        }
        g.drawCenteredString(font, "$accuracy%", mid, top + 32, cream)
        if (xp > 0) g.drawCenteredString(font, "+$xp XP", mid, top + 46, mint)
        if (left > 0) g.drawCenteredString(font, Component.translatable("work.rootandremedy.left", left),
            mid, top + 46 + if (xp > 0) 12 else 0, cream)
        return true
    }
}

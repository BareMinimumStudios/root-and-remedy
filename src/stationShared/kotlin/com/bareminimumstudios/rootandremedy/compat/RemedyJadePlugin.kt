package com.bareminimumstudios.rootandremedy.compat

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.*
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import snownee.jade.api.*
import snownee.jade.api.config.IPluginConfig

@WailaPlugin
class RemedyJadePlugin : IWailaPlugin {
    override fun register(registration: IWailaCommonRegistration) {
        registration.registerBlockDataProvider(Status, jadeStationType)
    }

    override fun registerClient(registration: IWailaClientRegistration) {
        registration.registerBlockComponent(Tooltip, Workstation::class.java)
    }

    // Only send summary numbers for this viewer. Never copy saved jobs or player IDs.
    private enum class Line(val arguments: Int) {
        BUSY(0), AVAILABLE(0), HOOKS(1), DRYING(2), READY(1), TEA(2), BEES(2), HONEY(1),
        FULL(0), GRIND(2), BREW(2), BOTTLE(1), STEEP(1), LIFT(0), POUR(1), BITTER(0),
        ROAST(1), OPEN(1), CLOSE(1), COLD(0)
    }

    private companion object {
        const val KEY = "rootandremedy:station"
    }

    object Status : IServerDataProvider<BlockAccessor> {
        override fun getUid() = remedyId("station")

        override fun appendServerData(tag: CompoundTag, accessor: BlockAccessor) {
            val config = RootAndRemedy.config
            if (!config.jadeStationStatus.get() && !config.jadeAvailability.get()) return
            val level = accessor.level
            val pos = PairedStation.anchor(level, accessor.position)
            val station = level.getBlockEntity(pos) as? StationInventory ?: return
            val data = mutableListOf<Int>()
            fun line(kind: Line, vararg values: Int) {
                data.add(kind.ordinal)
                for (value in values) data.add(value)
            }
            fun seconds(ticks: Int) = (ticks.coerceAtLeast(0) + 19) / 20
            if (config.jadeStationStatus.get()) when (station) {
                is DryingRack -> for (i in 0..3) {
                    if (station[i].isEmpty) continue
                    val time = seconds(station.ticksLeft(i))
                    when {
                        time == 0 -> line(Line.READY, i + 1)
                        station.ready(i) -> line(Line.TEA, i + 1, time)
                        else -> line(Line.DRYING, i + 1, time)
                    }
                }
                is WoodenHive -> {
                    line(Line.BEES, station.residents, station.capacity)
                    if (station.honeyReady) line(Line.FULL) else line(Line.HONEY, station.fullness)
                }
                is Mortar -> if (!station[0].isEmpty) line(Line.GRIND, station.grind.turns, station.strokesPerStage)
                is BrewingCauldron -> if (station.bottles > 0) line(Line.BOTTLE, station.bottles)
                    else station.stageTicksLeft?.let { line(Line.BREW, station.guideStage, seconds(it)) }
                is Alembic -> if (station.active) station.cutTicksLeft?.let {
                    line(if (station.collecting) Line.CLOSE else Line.OPEN, seconds(it))
                }
                is TeaKettle -> when {
                    !station.heated && (station.roastTicks >= 0 || station.running && !station.ready) -> line(Line.COLD)
                    station.roastTicks >= 0 -> line(Line.ROAST, station.roastTicks / 20)
                    station.bitter -> line(Line.BITTER)
                    station.finished -> line(Line.POUR, station.servings)
                    station.running && station.ready -> line(Line.LIFT)
                    station.running -> line(Line.STEEP, seconds(station.steep.ticks + station.steep.degrees - 20 - station.elapsed))
                }
                else -> return
            }
            if (config.jadeAvailability.get()) {
                if (station is DryingRack) {
                    line(Line.HOOKS, (0..3).count { station[it].isEmpty && !station.hookBusy(it, accessor.player, level.gameTime) })
                } else if (station is WoodenHive || station is TeaKettle || station is Mortar ||
                    station is BrewingCauldron || station is Alembic) {
                    line(if (station.reservedForOther(accessor.player, level.gameTime)) Line.BUSY else Line.AVAILABLE)
                }
            }
            if (data.isNotEmpty()) tag.putIntArray(KEY, data.toIntArray())
        }
    }

    object Tooltip : IBlockComponentProvider {
        override fun getUid() = remedyId("station")

        override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
            val data = accessor.serverData.stationData(KEY)
            var i = 0
            while (i < data.size) {
                val line = Line.entries.getOrNull(data[i++]) ?: return
                if (i + line.arguments > data.size) return
                val args = Array<Any>(line.arguments) { data[i++] }
                tooltip.add(Component.translatable("jade.rootandremedy.${line.name.lowercase()}", *args))
            }
        }
    }
}

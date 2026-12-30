package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.RemedyStations
import com.bareminimumstudios.rootandremedy.station.StationInventory
import com.pockyl.diegesis.api.client.DiegesisClient
import com.pockyl.diegesis.api.client.StationBehavior
import com.pockyl.diegesis.api.client.StationView
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.Identifier

/** Keep the book, hotbar and continuous drags over the server-confirmed Diegesis scene. */
object RemedyViews : StationBehavior {
    fun register() {
        DiegesisClient.registerChildScreen { it is StationFocus }
        RemedyStations.names.forEach { name ->
            DiegesisClient.registerBehavior(remedyId(name)) { this }
        }
    }

    override fun onOpen(view: StationView) {
        val game = Minecraft.getInstance()
        val station = view.level().getBlockEntity(view.pos()) as? StationInventory
        if (station == null || !DiegesisClient.isStationScreen(game.gui.screen())) {
            view.leave()
            return
        }
        game.gui.setScreen(StationFocus(station, view))
    }

    override fun onEffect(view: StationView, effect: Identifier, node: String?, data: CompoundTag) {
        if (!view.isFocused && effect == HandMotion.gesture) HandMotion.receive(view, data)
    }

    override fun frame(view: StationView, deltaSeconds: Float) {
        if (!view.isFocused) {
            HandMotion.animate(view, deltaSeconds)
            return
        }
        val screen = Minecraft.getInstance().gui.screen() as? StationFocus ?: return
        if (screen.view === view) screen.advanceCamera()
    }
}

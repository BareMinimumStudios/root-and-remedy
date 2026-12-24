package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.levelgen.Heightmap

object FlightLane {
    // Two blocks deep and two high. Flowers are fine, fences and glass are not.
    fun clear(level: Level, pos: BlockPos, state: BlockState): Boolean {
        val rear = PairedStation.facing(state).opposite
        var outdoor = !RootAndRemedy.config.requireOpenSky.get()
        for (step in 1..2) {
            val at = pos.relative(rear, step)
            if (!level.worldBorder.isWithinBounds(at) || !level.hasChunkAt(at)) return false
            for (y in 0..1) {
                val cell = at.above(y)
                val block = level.getBlockState(cell)
                if (!block.fluidState.isEmpty || !block.getCollisionShape(level, cell).isEmpty) return false
            }
            // Sky light alone also passes through a sealed glass roof.
            if (!outdoor && level.dimensionType().hasSkyLight() &&
                level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.x, at.z) <= at.y + 2) outdoor = true
        }
        return outdoor
    }
}

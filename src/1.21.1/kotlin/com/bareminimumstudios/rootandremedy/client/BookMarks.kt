package com.bareminimumstudios.rootandremedy.client

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.station.StationInventory
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties
import net.minecraft.client.Minecraft
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.ResourceLocation
import org.slf4j.LoggerFactory

/** Remember an explicit choice by registry ID. A bookmark never starts or selects a server recipe. */
internal object BookMarks {
    private val file by lazy { Minecraft.getInstance().gameDirectory.toPath().resolve("config/rootandremedy-bookmarks.properties") }
    private val logger = LoggerFactory.getLogger("RootAndRemedy")
    private val marks by lazy {
        val data = Properties()
        try {
            if (Files.isRegularFile(file)) Files.newBufferedReader(file).use { data.load(it) }
        } catch (error: IOException) {
            logger.warn("Could not read recipe bookmarks", error)
        } catch (error: IllegalArgumentException) {
            logger.warn("Malformed recipe bookmarks", error)
        }
        data
    }

    private fun key(station: StationInventory) = BuiltInRegistries.BLOCK.getKey(station.blockState.block).toString()

    fun read(station: StationInventory): ResourceLocation? {
        if (!RootAndRemedy.config.bookBookmarks.get()) return null
        return marks.getProperty(key(station))?.let(ResourceLocation::tryParse)
    }

    fun toggle(station: StationInventory, id: ResourceLocation) {
        if (!RootAndRemedy.config.bookBookmarks.get()) return
        val key = key(station)
        if (marks.getProperty(key) == id.toString()) marks.remove(key) else marks.setProperty(key, id.toString())
        try {
            Files.createDirectories(file.parent)
            val temp = Files.createTempFile(file.parent, "bookmarks", ".tmp")
            try {
                Files.newBufferedWriter(temp).use { marks.store(it, "Root & Remedy") }
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temp)
            }
        } catch (error: IOException) {
            logger.warn("Could not save recipe bookmarks", error)
        }
    }
}

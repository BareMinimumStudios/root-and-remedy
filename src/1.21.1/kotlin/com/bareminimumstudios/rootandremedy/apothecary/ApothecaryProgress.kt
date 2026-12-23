package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import java.util.UUID
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData

class ApothecaryProgress : SavedData() {
    private data class Record(val xp: Long, val recent: List<ResourceLocation>, val cooldownUntil: Long = 0)

    private val records = mutableMapOf<UUID, Record>()
    private val step get() = RootAndRemedy.config.masteryStep.get()

    fun cooldown(id: UUID, now: Long): Int {
        val until = records[id]?.cooldownUntil ?: return 0
        return (until - now).takeIf { it in 1..7200 }?.toInt() ?: 0
    }

    fun startCooldown(id: UUID, now: Long, duration: Int) {
        val record = records[id] ?: Record(0, emptyList())
        records[id] = record.copy(cooldownUntil = now + duration)
        setDirty()
    }

    fun experience(id: UUID) = records[id]?.xp ?: 0L
    fun level(id: UUID) = Mastery.level(experience(id), step)
    fun remaining(id: UUID): Long {
        val level = level(id)
        return if (level == Mastery.MAX_LEVEL) 0 else Mastery.minimumXp(level + 1, step) - experience(id)
    }

    fun finish(id: UUID, recipe: ResourceLocation, required: Int, difficulty: Int, quality: Quality): Int {
        val previous = records[id]
        val config = RootAndRemedy.config
        val window = config.recipeMemory.get()
        val recent = previous?.recent.orEmpty().takeLast(window)
        val reward = Mastery.reward(level(id), required, difficulty, quality, recent.count { it == recipe },
            config.masteryRewardPercent.get(), config.repeatPenalty.get(), config.recipeLifetime.get())
        if (reward == 0) return 0
        val xp = minOf(experience(id) + reward, Mastery.minimumXp(Mastery.MAX_LEVEL, step))
        val earned = (xp - experience(id)).toInt()
        records[id] = Record(xp, (recent + recipe).takeLast(window), previous?.cooldownUntil ?: 0)
        setDirty()
        return earned
    }

    override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
        val players = CompoundTag()
        for ((id, record) in records) {
            val entry = CompoundTag()
            entry.putLong("xp", record.xp)
            entry.putString("recent", record.recent.joinToString(","))
            entry.putLong("cooldownUntil", record.cooldownUntil)
            players.put(id.toString(), entry)
        }
        tag.put("players", players)
        return tag
    }

    companion object {
        private fun load(tag: CompoundTag): ApothecaryProgress {
            val data = ApothecaryProgress()
            val players = tag.getCompound("players")
            for (key in players.allKeys) {
                val id = runCatching { UUID.fromString(key) }.getOrNull() ?: continue
                val entry = players.getCompound(key)
                val xp = entry.getLong("xp").coerceIn(0, 100_000_000L)
                val recipe = ResourceLocation.tryParse(entry.getString("recipe"))
                val recent = if (entry.contains("recent")) {
                    entry.getString("recent").split(',').takeLast(12).mapNotNull(ResourceLocation::tryParse)
                } else List(entry.getInt("repeats").coerceIn(0, 12)) { recipe }.filterNotNull()
                data.records[id] = Record(xp, recent,
                    entry.getLong("cooldownUntil"))
            }
            return data
        }

        @Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS") // No vanilla data fixer exists for mod data.
        fun get(server: MinecraftServer): ApothecaryProgress = server.overworld().dataStorage.computeIfAbsent(
            Factory(::ApothecaryProgress, { tag, _ -> load(tag) }, null), "rootandremedy_mastery"
        )
    }
}

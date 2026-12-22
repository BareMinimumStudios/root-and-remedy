package com.bareminimumstudios.rootandremedy.station

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.apothecary.Pollination
import com.bareminimumstudios.rootandremedy.herb.HerbBlock
import com.bareminimumstudios.rootandremedy.remedyId
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.mojang.serialization.Codec
import com.mojang.serialization.JsonOps
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener
import net.minecraft.tags.BlockTags
import net.minecraft.tags.TagKey
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf

data class HoneyVariety(
    val flowers: String, val biome: String, val dominance: Int, val ticks: Int,
    val color: Int, val stability: Int
) {
    val flowerTag = flowers.takeIf { it.isNotEmpty() }?.let { TagKey.create(Registries.BLOCK, ResourceLocation.parse(it)) }
    val biomeTag = biome.takeIf { it.isNotEmpty() }?.let { TagKey.create(Registries.BIOME, ResourceLocation.parse(it)) }

    companion object {
        private val wildflower = remedyId("wildflower")
        private val codec = RecordCodecBuilder.create<HoneyVariety> { builder ->
            builder.group(
                Codec.STRING.optionalFieldOf("flowers", "").forGetter(HoneyVariety::flowers),
                Codec.STRING.optionalFieldOf("biome", "").forGetter(HoneyVariety::biome),
                Codec.intRange(1, 100).optionalFieldOf("dominance", 60).forGetter(HoneyVariety::dominance),
                Codec.intRange(40, 800000).fieldOf("ticks").forGetter(HoneyVariety::ticks),
                Codec.intRange(0, 0xffffff).fieldOf("color").forGetter(HoneyVariety::color),
                Codec.intRange(0, 15).optionalFieldOf("stability", 0).forGetter(HoneyVariety::stability)
            ).apply(builder, ::HoneyVariety)
        }

        @Volatile var varieties: Map<ResourceLocation, HoneyVariety> = emptyMap()
            private set

        data class Bloom(val id: ResourceLocation, val duration: Int, val residents: Int)

        fun survey(level: ServerLevel, pos: BlockPos): Bloom? {
            val config = RootAndRemedy.config
            val radius = config.hiveRadius.get()
            val biome = level.getBiome(pos)
            val local = varieties.filterValues { it.biomeTag == null || biome.`is`(it.biomeTag) }
            var count = 0
            var competitors = 0
            var total = 0.0
            val scores = mutableMapOf<ResourceLocation, Double>()
            val hives = PreparationStations.hives.map(PreparationStations::block)
            // Resolve each intersecting chunk once. Never load a neighbour to survey its flowers.
            val minX = (pos.x - radius) shr 4
            val minZ = (pos.z - radius) shr 4
            val width = ((pos.x + radius) shr 4) - minX + 1
            val depth = ((pos.z + radius) shr 4) - minZ + 1
            val chunks = Array(width * depth) { i ->
                level.chunkSource.getChunkNow(minX + i % width, minZ + i / width)
            }
            for (spot in BlockPos.betweenClosed(pos.offset(-radius, -3, -radius), pos.offset(radius, 3, radius))) {
                val distance = spot.distSqr(pos).toInt()
                if (distance == 0 || distance > radius * radius) continue
                val chunk = chunks[((spot.z shr 4) - minZ) * width + (spot.x shr 4) - minX] ?: continue
                val state = chunk.getBlockState(spot)
                if (state.isAir) continue
                if (state.block in hives) {
                    competitors++
                    continue
                }
                val block = state.block
                if (block is HerbBlock && !block.isMaxAge(state)) continue
                if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) &&
                    state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) continue
                val weight = Pollination.weight(distance)
                var flower = state.`is`(BlockTags.FLOWERS) || block is HerbBlock
                for ((id, type) in local) {
                    if (type.flowerTag == null || !state.`is`(type.flowerTag)) continue
                    flower = true
                    scores[id] = (scores[id] ?: 0.0) + weight
                }
                if (flower) {
                    total += weight
                    count++
                }
            }
            if (count < config.minimumFlowers.get()) return null
            val winner = scores.filter { (id, score) ->
                Pollination.qualifies(score, total, local.getValue(id).dominance)
            }.maxByOrNull { it.value }?.key
            val region = local.entries.firstOrNull { it.value.flowerTag == null && it.value.biomeTag != null }
            val id = winner ?: region?.key ?: wildflower
            val definition = local[id] ?: return null
            return Bloom(id, Pollination.ticks(definition.ticks, count, competitors, config.honeySpeed.get()),
                Pollination.residents(count, competitors))
        }
    }

    open class Loader : SimpleJsonResourceReloadListener(Gson(), "rootandremedy/honey") {
        override fun apply(files: Map<ResourceLocation, JsonElement>, manager: ResourceManager, profiler: ProfilerFiller) {
            val definitions = files.toSortedMap().mapValues { (id, json) ->
                codec.parse(JsonOps.INSTANCE, json).getOrThrow { IllegalArgumentException("$id: $it") }
            }
            require(definitions.containsKey(wildflower)) { "Missing fallback honey variety" }
            varieties = definitions
        }
    }
}

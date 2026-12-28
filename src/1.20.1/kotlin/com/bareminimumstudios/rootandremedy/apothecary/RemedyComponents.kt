package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.legacy.*
import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.StringRepresentable

enum class Consistency : StringRepresentable {
    COARSE, MEDIUM, FINE;

    override fun getSerializedName() = name.lowercase()
}

data class GroundHerb(val consistency: Consistency, val accuracy: Int)
data class Batch(val recipe: ResourceLocation, val quality: Quality, val accuracy: Int, val color: Int)
data class Coating(val effect: ResourceLocation, val duration: Int, val amplifier: Int, val charges: Int)

data class Dose(val effect: ResourceLocation, val duration: Int, val amplifier: Int, val healing: Float)

object RemedyComponents {
    private fun <T : Any> persistent(codec: Codec<T>): StackKey<T> = StackKey(codec)

    val consistencyCodec = StringRepresentable.fromEnum(Consistency::values)
    val qualityCodec: Codec<Quality> = Codec.intRange(0, Quality.entries.lastIndex)
        .xmap({ Quality.entries[it] }, Quality::ordinal)

    val ground = persistent(RecordCodecBuilder.create<GroundHerb> { builder ->
        builder.group(
            consistencyCodec.fieldOf("consistency").forGetter(GroundHerb::consistency),
            Codec.intRange(0, 100).fieldOf("accuracy").forGetter(GroundHerb::accuracy)
        ).apply(builder, ::GroundHerb)
    })
    val dried = persistent(Codec.BOOL)
    val honey = persistent(ResourceLocation.CODEC)
    val batch = persistent(RecordCodecBuilder.create<Batch> { builder ->
        builder.group(
            ResourceLocation.CODEC.fieldOf("recipe").forGetter(Batch::recipe),
            qualityCodec.fieldOf("quality").forGetter(Batch::quality),
            Codec.intRange(0, 100).fieldOf("accuracy").forGetter(Batch::accuracy),
            Codec.intRange(0, 0xffffff).fieldOf("color").forGetter(Batch::color)
        ).apply(builder, ::Batch)
    })
    val coating = persistent(RecordCodecBuilder.create<Coating> { builder ->
        builder.group(
            ResourceLocation.CODEC.fieldOf("effect").forGetter(Coating::effect),
            Codec.intRange(1, 72000).fieldOf("duration").forGetter(Coating::duration),
            Codec.intRange(0, 4).fieldOf("amplifier").forGetter(Coating::amplifier),
            Codec.intRange(1, 4096).fieldOf("charges").forGetter(Coating::charges)
        ).apply(builder, ::Coating)
    })

    val dose = persistent(RecordCodecBuilder.create<Dose> { builder ->
        builder.group(
            ResourceLocation.CODEC.fieldOf("effect").forGetter(Dose::effect),
            Codec.intRange(0, 126000).fieldOf("duration").forGetter(Dose::duration),
            Codec.intRange(0, 4).fieldOf("amplifier").forGetter(Dose::amplifier),
            Codec.floatRange(0f, 20f).fieldOf("healing").forGetter(Dose::healing)
        ).apply(builder, ::Dose)
    })

    val servings = persistent(Codec.intRange(1, 3))
    val secondary = persistent(ResourceLocation.CODEC)
    val infusion = persistent(Codec.INT)

    val maker = persistent(Codec.STRING)

    val color = persistent(Codec.INT.xmap({ DyedItemColor(it, false) }, { it.rgb }))
    val types = mapOf(
        "color" to color,
        "maker" to maker,
        "servings" to servings,
        "secondary" to secondary,
        "infusion" to infusion,
        "dose" to dose,
        "ground" to ground,
        "dried" to dried,
        "honey" to honey,
        "batch" to batch,
        "coating" to coating
    )
}

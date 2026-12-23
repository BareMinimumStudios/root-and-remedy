package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import java.util.function.BiConsumer
import net.minecraft.core.Holder
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeMap
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Player

class Caffeinated : MobEffect(MobEffectCategory.BENEFICIAL, 0xb47044) {
    // Amplifier selects a profile. The three bonuses need not be multiples of one another.
    override fun createModifiers(amplifier: Int, consumer: BiConsumer<Holder<Attribute>, AttributeModifier>) {
        val roast = Coffee.entries.getOrNull(amplifier) ?: return
        consumer.accept(Attributes.BLOCK_BREAK_SPEED,
            AttributeModifier(id, speed(roast) / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE))
    }

    override fun addAttributeModifiers(attributes: AttributeMap, amplifier: Int) {
        removeAttributeModifiers(attributes)
        createModifiers(amplifier) { type, modifier -> attributes.getInstance(type)?.addTransientModifier(modifier) }
    }

    override fun removeAttributeModifiers(attributes: AttributeMap) {
        attributes.getInstance(Attributes.BLOCK_BREAK_SPEED)?.removeModifier(id)
    }

    companion object {
        private val id = remedyId("caffeinated")
        fun speed(roast: Coffee) = RootAndRemedy.config.coffeeSpeed.get()[roast.name.lowercase()] ?: roast.percent

        fun durationTicks(roast: Coffee): Int {
            val config = RootAndRemedy.config
            val seconds = config.coffeeDuration.get()[roast.name.lowercase()] ?: roast.seconds
            return seconds * 20 * config.caffeineSeconds.get() / 60
        }

        fun drink(player: Player, roast: Coffee) {
            val ticks = durationTicks(roast)
            if (ticks == 0 || speed(roast) == 0) return
            val effect = BuiltInRegistries.MOB_EFFECT.getHolder(id).orElseThrow()
            // Replace the old dose, including vanilla's hidden weaker effect queue.
            player.removeEffect(effect)
            player.addEffect(MobEffectInstance(effect, ticks, roast.ordinal, false, false, true))
        }
    }
}

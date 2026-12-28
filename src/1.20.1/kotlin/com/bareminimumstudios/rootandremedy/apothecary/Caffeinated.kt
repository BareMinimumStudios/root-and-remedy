package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.legacy.*
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.player.Player

class Caffeinated : MobEffect(MobEffectCategory.BENEFICIAL, 0xb47044) {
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
            val effect = BuiltInRegistries.MOB_EFFECT.getOptional(id).orElseThrow()
            // Replace the old dose, including vanilla's hidden weaker effect queue.
            player.removeEffect(effect)
            player.addEffect(MobEffectInstance(effect, ticks, roast.ordinal, false, false, true))
        }
    }
}

package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes

class OilAilment(private val key: String, color: Int) : MobEffect(MobEffectCategory.HARMFUL, color) {
    init {
        if (key == "corrosive") addAttributeModifier(Attributes.ARMOR, remedyId("corrosion"), -2.0, AttributeModifier.Operation.ADD_VALUE)
    }

    override fun shouldApplyEffectTickThisTick(duration: Int, amplifier: Int) = when (key) {
        "hemorrhagic" -> duration % RootAndRemedy.config.bleedInterval.get() == 0
        "frostbite" -> true
        "repellent" -> duration % 5 == 0
        else -> false
    }

    override fun applyEffectTick(entity: LivingEntity, amplifier: Int): Boolean {
        if (entity.level() !is ServerLevel) return true
        val config = RootAndRemedy.config
        if (config.enabledOils.get()[key] == false) return false
        when (key) {
            "hemorrhagic" -> entity.hurt(entity.damageSources().magic(), 1f + amplifier)
            "frostbite" -> if (entity.canFreeze()) {
                entity.ticksFrozen = minOf(entity.ticksRequiredToFreeze + 3, entity.ticksFrozen + config.frostRate.get() * (1 + amplifier))
            }
            "repellent" -> if (entity is Mob) {
                val attacker = entity.lastHurtByMob ?: entity.target ?: return true
                entity.target = null
                val away = entity.position().subtract(attacker.position()).normalize().scale(5.0 + amplifier * 1.5)
                entity.navigation.moveTo(entity.x + away.x, entity.y, entity.z + away.z, config.retreatSpeed.get() / 100.0)
            }
        }
        return true
    }
}

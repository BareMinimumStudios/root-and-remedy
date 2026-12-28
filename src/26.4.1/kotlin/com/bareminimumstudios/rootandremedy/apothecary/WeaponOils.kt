package com.bareminimumstudios.rootandremedy.apothecary

import net.minecraft.util.Prediction
import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.entity.LightningBolt
import net.minecraft.world.entity.projectile.arrow.SpectralArrow
import net.minecraft.server.level.ServerLevel
import java.util.WeakHashMap
import java.util.Optional
import kotlin.random.Random
import net.minecraft.world.item.alchemy.PotionContents
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.tags.EntityTypeTags
import net.minecraft.tags.TagKey
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.damagesource.DamageTypes
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.arrow.AbstractArrow
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.Enchantments

object WeaponOils {
    private val coatable = TagKey.create(Registries.ITEM, remedyId("coatable"))
    private val excluded = TagKey.create(Registries.ITEM, remedyId("uncoatable"))
    private fun eligible(stack: ItemStack) = stack.`is`(coatable) && !stack.`is`(excluded) && stack.count == 1
    private val consecrated = remedyId("consecrated")
    private val insecticidal = remedyId("insecticidal")
    private val fire = remedyId("incendiary")
    private val arrowFire = remedyId("incendiary_arrow")
    private val conflicts = mapOf(
        consecrated to Enchantments.SMITE, insecticidal to Enchantments.BANE_OF_ARTHROPODS,
        fire to Enchantments.FIRE_ASPECT, arrowFire to Enchantments.FLAME,
        remedyId("honing") to Enchantments.SHARPNESS, remedyId("preservative") to Enchantments.UNBREAKING,
        remedyId("reinforced_arrow") to Enchantments.POWER, remedyId("penetrating_arrow") to Enchantments.PIERCING,
        remedyId("concussive") to Enchantments.PUNCH,
        remedyId("repulsion") to Enchantments.KNOCKBACK,
        remedyId("stormcaller") to Enchantments.CHANNELING,
        remedyId("returning") to Enchantments.LOYALTY,
        remedyId("torrent") to Enchantments.RIPTIDE,
        remedyId("gravity") to Enchantments.DENSITY,
        remedyId("sundering") to Enchantments.BREACH,
        remedyId("echo") to Enchantments.MULTISHOT,
        remedyId("rejuvenating") to Enchantments.MENDING,
        remedyId("fortune") to Enchantments.LOOTING,
        remedyId("brine") to Enchantments.IMPALING
    )
    val effects = conflicts.keys + (OilRules.ailments.keys + "silverleaf").map(::remedyId) + listOf("poison", "wither", "weakness", "slowness")
        .map(Identifier::withDefaultNamespace)
    private val supernatural = TagKey.create(Registries.ENTITY_TYPE, remedyId("supernatural"))
    private val repelled = TagKey.create(Registries.ENTITY_TYPE, remedyId("repelled"))
    private val config get() = RootAndRemedy.config
    private fun allowed(effect: Identifier) = effect in effects && config.enabledOils.get()[effect.path] != false
    fun enabled(effect: Identifier) = allowed(effect) && (effect.path !in OilRules.arrowOnly || percent(effect.path) > 0)
    private fun percent(key: String) = OilRules.arrowPercent[key]?.let { config.arrowDuration.get()[key] ?: it } ?: 0

    fun describe(oil: Coating): Component? {
        if (oil.effect.path !in OilRules.names || oil.effect.namespace != "rootandremedy") return null
        return Component.translatable(oil.effect.toLanguageKey("effect") + ".description")
    }

    fun hint(oil: Coating) = when {
        !enabled(oil.effect) -> "disabled"
        oil.effect.path in OilRules.arrowOnly -> "arrows"
        oil.effect.path in tridentOils -> "trident"
        oil.effect.path == "gravity" -> "mace"
        percent(oil.effect.path) > 0 -> "both"
        else -> "weapon"
    }

    private val tridentOils = setOf("returning", "torrent")

    private fun fits(stack: ItemStack, key: String) = when (key) {
        in tridentOils -> stack.`is`(Items.TRIDENT)
        "gravity" -> stack.`is`(Items.MACE)
        "rejuvenating" -> stack.isDamageableItem
        else -> true
    }

    private val lastHit = WeakHashMap<ServerPlayer, Long>()

    fun arrows(oil: Coating) = if (enabled(oil.effect)) percent(oil.effect.path) else 0

    fun exclusions(oil: Coating): List<Component> = buildList {
        conflicts[oil.effect]?.let { add(Component.translatable(it.identifier().toLanguageKey("enchantment"))) }
        when (oil.effect.path) {
            "returning", "stormcaller" -> add(Component.translatable("enchantment.minecraft.riptide"))
            "torrent" -> {
                add(Component.translatable("enchantment.minecraft.loyalty"))
                add(Component.translatable("enchantment.minecraft.channeling"))
            }
        }
    }

    private fun conflicts(stack: ItemStack, oil: Coating): Boolean {
        val incompatible = when (oil.effect.path) {
            "returning", "stormcaller" -> Enchantments.RIPTIDE
            "torrent" -> Enchantments.LOYALTY
            else -> null
        }
        if (incompatible != null && stack.enchantments.keySet().any { it.`is`(incompatible) }) return true
        if (oil.effect.path == "torrent" && stack.enchantments.keySet().any { it.`is`(Enchantments.CHANNELING) }) return true
        val enchantment = conflicts[oil.effect] ?: return false
        return stack.get(DataComponents.ENCHANTMENTS)?.keySet()?.any { it.`is`(enchantment) } == true
    }

    fun apply(player: Player, bottle: ItemStack): InteractionResult {
        return applyTo(player, bottle, player.offhandItem, false)
    }

    fun fromCursor(player: Player, bottle: ItemStack, slot: Slot): Boolean {
        val target = slot.item
        if (target.isEmpty || !target.`is`(coatable) && !target.`is`(Items.ARROW)) return false
        // Recipe outputs and other read-only slots must never be modified in place.
        if (!slot.mayPickup(player) || !slot.mayPlace(target)) return true
        if (player is ServerPlayer && player.containerMenu.carried === bottle) {
            applyTo(player, bottle, target, true)
            slot.setChanged()
        }
        return true
    }

    private fun applyTo(player: Player, bottle: ItemStack, target: ItemStack, cursor: Boolean): InteractionResult {
        val oil = bottle.get(RemedyComponents.coating) ?: return InteractionResult.FAIL
        val arrows = target.`is`(Items.ARROW)
        val key = oil.effect.path
        val eligible = if (arrows) percent(key) > 0 && !target.`is`(excluded) else key !in OilRules.arrowOnly && eligible(target) && fits(target, key)
        val failure = when {
            !enabled(oil.effect) -> "disabled"
            arrows && percent(key) == 0 -> "no_arrows"
            target.`is`(excluded) -> "excluded"
            !eligible -> hint(oil)
            target.get(RemedyComponents.coating)?.let { enabled(it.effect) } == true -> "occupied"
            conflicts(target, oil) -> "conflict"
            else -> null
        }
        if (failure != null) {
            if (player is ServerPlayer) {
                val message = when {
                    !config.explainOilFailures.get() -> Component.translatable("oil.rootandremedy.invalid")
                    failure == "conflict" -> Component.translatable("oil.rootandremedy.conflict",
                        exclusions(oil).foldIndexed(Component.empty()) { index, text, name ->
                            if (index > 0) text.append(", ")
                            text.append(name)
                        })
                    else -> Component.translatable("oil.rootandremedy.$failure")
                }
                player.sendOverlayMessage(message.withColor(0xFF927F))
            }
            return InteractionResult.FAIL
        }
        if (player !is ServerPlayer) return InteractionResult.SUCCESS
        val remaining = if (arrows) OilRules.remaining(oil.charges, target.count) else 0
        if (arrows) {
            val count = minOf(target.count, oil.charges)
            // Use tipped ammunition so vanilla Infinity cannot duplicate a finite coating.
            val dipped = target.transmuteCopy(Items.TIPPED_ARROW, count)
            dipped.set(RemedyComponents.coating, oil.copy(charges = 1, duration = OilRules.duration(oil.duration, percent(key))))
            val color = bottle.get(RemedyComponents.batch)?.color ?: 0x968949
            dipped.set(DataComponents.POTION_CONTENTS, PotionContents(Optional.empty(), Optional.of(color), emptyList(), Optional.empty()))
            dipped.set(DataComponents.CUSTOM_NAME, Component.translatable("oil.rootandremedy.arrow",
                Component.translatable(oil.effect.toLanguageKey("effect"))))
            target.shrink(count)
            player.inventory.placeItemBackInInventory(dipped, Prediction.SERVER_ONLY)
        } else {
            target.set(RemedyComponents.coating, oil)
        }
        if (!player.isCreative) {
            if (remaining > 0 && bottle.count == 1) {
                bottle.set(RemedyComponents.coating, oil.copy(charges = remaining))
            } else {
                val returned = if (remaining == 0) ItemStack(Items.GLASS_BOTTLE)
                else bottle.copyWithCount(1).apply { set(RemedyComponents.coating, oil.copy(charges = remaining)) }
                bottle.shrink(1)
                if (cursor && bottle.isEmpty) player.containerMenu.carried = returned
                else player.inventory.placeItemBackInInventory(returned, Prediction.SERVER_ONLY)
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.45f, 0.85f)
        return InteractionResult.CONSUME
    }

    private fun melee(source: DamageSource): ItemStack? {
        if (!source.`is`(DamageTypes.PLAYER_ATTACK)) return null
        val player = source.directEntity as? ServerPlayer ?: return null
        val stack = player.mainHandItem
        if (!stack.has(RemedyComponents.coating) || !eligible(stack)) return null
        // Sweeping and multi-target swings resolve several damage calls on the same server tick.
        val last = lastHit[player]
        if (last != null && player.level().gameTime - last in 0L until RootAndRemedy.config.oilInterval.get().toLong()) return null
        return stack
    }

    private fun applies(target: LivingEntity, oil: Coating) = when (oil.effect) {
        consecrated -> target.type.builtInRegistryHolder().`is`(EntityTypeTags.SENSITIVE_TO_SMITE)
        insecticidal -> target.type.builtInRegistryHolder().`is`(EntityTypeTags.SENSITIVE_TO_BANE_OF_ARTHROPODS)
        remedyId("brine") -> target.type.builtInRegistryHolder().`is`(EntityTypeTags.SENSITIVE_TO_IMPALING)
        remedyId("silverleaf") -> target.type.builtInRegistryHolder().`is`(supernatural)
        remedyId("repellent") -> target.type.builtInRegistryHolder().`is`(repelled)
        remedyId("frostbite") -> target.canFreeze()
        else -> oil.effect.path != "preservative"
    }

    fun preserve(stack: ItemStack, wear: Int): Int {
        if (wear <= 0) return wear
        val oil = stack.get(RemedyComponents.coating) ?: return wear
        if (oil.effect.path != "preservative" || !enabled(oil.effect) || !eligible(stack) ||
            conflicts(stack, oil) || Random.nextInt(100) >= config.preservationChance.get() * strength(oil)) return wear
        spend(stack, oil)
        return wear - 1
    }

    private fun spend(stack: ItemStack, oil: Coating, amount: Int = 1) {
        if (oil.charges <= amount) stack.remove(RemedyComponents.coating)
        else stack.set(RemedyComponents.coating, oil.copy(charges = oil.charges - amount))
    }

    private fun maximum(key: String) = config.oilStrength.get()[key] ?: OilRules.strengths.getValue(key)

    fun potency(key: String, quality: Quality, fallback: Int): Int {
        if (!config.qualityOils.get() || key !in OilRules.strengths) return fallback
        return quality.amplifier(maximum(key))
    }

    fun strength(oil: Coating) = minOf(oil.amplifier + 1, maximum(oil.effect.path))

    private fun coating(stack: ItemStack, key: String): Coating? {
        val oil = stack.get(RemedyComponents.coating) ?: return null
        return oil.takeIf { it.effect.path == key && enabled(it.effect) && eligible(stack) &&
            fits(stack, key) && !conflicts(stack, it) }
    }

    fun level(stack: ItemStack, key: String) = coating(stack, key)?.let(::strength) ?: 0

    fun consume(stack: ItemStack, key: String) {
        coating(stack, key)?.let { spend(stack, it) }
    }

    fun repair(player: ServerPlayer, xp: Int): Int {
        if (xp <= 0) return xp
        if (!player.mainHandItem.isDamaged && !player.offhandItem.isDamaged) return xp
        for (stack in listOf(player.mainHandItem, player.offhandItem)) {
            if (!stack.isDamaged) continue
            val oil = coating(stack, "rejuvenating") ?: continue
            val rate = strength(oil)
            val used = minOf(xp, oil.charges, (stack.damageValue + rate - 1) / rate)
            stack.damageValue = (stack.damageValue - used * rate).coerceAtLeast(0)
            spend(stack, oil, used)
            return xp - used
        }
        return xp
    }

    fun fortune(target: LivingEntity, source: DamageSource): Int {
        val oil = active(target, source) ?: return 0
        return if (oil.effect.path == "fortune") strength(oil) else 0
    }

    fun armor(target: LivingEntity, source: DamageSource, incoming: Float, reduced: Float): Float {
        if (incoming <= reduced) return reduced
        val oil = active(target, source) ?: return reduced
        if (oil.effect.path != "sundering") return reduced
        return reduced + (incoming - reduced) * strength(oil) * 0.15f
    }

    fun echo(arrow: AbstractArrow) {
        if (arrow.tickCount > 1 || arrow.level().isClientSide) return
        val oil = arrowOil(arrow) ?: return
        if (oil.effect.path != "echo") return
        val owner = arrow.owner as? LivingEntity ?: return
        val motion = arrow.deltaMovement
        if (motion.lengthSqr() < 0.001) return
        clearArrow(arrow)
        for (angle in listOf(-0.16f, 0.16f)) {
            val extra = SpectralArrow(arrow.level(), owner, ItemStack(Items.SPECTRAL_ARROW), null)
            extra.setPos(arrow.x, arrow.y, arrow.z)
            extra.deltaMovement = motion.yRot(angle)
            extra.pickup = AbstractArrow.Pickup.DISALLOWED
            extra.setBaseDamage(0.5 + 0.35 * strength(oil))
            extra.addTag("rootandremedy.echo")
            arrow.level().addFreshEntity(extra)
        }
    }

    private fun clearArrow(arrow: AbstractArrow) {
        val ammo = arrow.pickupItemStackOrigin
        ammo.remove(RemedyComponents.coating)
        ammo.remove(DataComponents.CUSTOM_NAME)
        ammo.remove(DataComponents.POTION_CONTENTS)
    }

    fun blockEcho(arrow: AbstractArrow, target: LivingEntity) =
        target is Player && !config.oilPvp.get() && "rootandremedy.echo" in arrow.entityTags()

    private fun arrowOil(arrow: AbstractArrow): Coating? {
        val ammo = arrow.pickupItemStackOrigin
        val oil = ammo.get(RemedyComponents.coating) ?: return null
        if (!ammo.`is`(Items.TIPPED_ARROW) || ammo.`is`(excluded) || !enabled(oil.effect) ||
            percent(oil.effect.path) == 0 || arrow.weaponItem?.let { conflicts(it, oil) } == true) return null
        return oil
    }

    fun piercing(arrow: AbstractArrow, target: LivingEntity): Byte {
        if (target is Player && !config.oilPvp.get()) return 0
        val oil = arrowOil(arrow) ?: return 0
        if (oil.effect.path != "penetrating_arrow") return 0
        return (config.oilPiercing.get() + strength(oil) - 1).coerceAtMost(5).toByte()
    }

    private fun active(target: LivingEntity, source: DamageSource): Coating? {
        if (target is Player && !config.oilPvp.get()) return null
        val arrow = source.directEntity as? AbstractArrow
        val oil = if (arrow != null) arrowOil(arrow) ?: return null else {
            val stack = melee(source) ?: return null
            val coating = stack.get(RemedyComponents.coating) ?: return null
            if (!fits(stack, coating.effect.path) || coating.effect.path in OilRules.arrowOnly || !enabled(coating.effect) || conflicts(stack, coating)) return null
            coating
        }
        return oil.takeIf { applies(target, it) }
    }

    private fun damage(oil: Coating): Int? {
        if (oil.effect == consecrated || oil.effect == insecticidal) return config.oilBonusQuarterHearts.get()
        val key = oil.effect.path
        return OilRules.damage[key]?.let { config.oilDamage.get()[key] ?: it }
    }

    fun bonus(target: LivingEntity, source: DamageSource): Float {
        val oil = active(target, source) ?: return 0f
        if (oil.effect.path == "stormcaller") {
            return if (canStrike(target, source)) (strength(oil) - 1) * 1.5f else 0f
        }
        if (oil.effect.path == "gravity") {
            val player = source.directEntity as? ServerPlayer ?: return 0f
            if (player.isFallFlying || player.fallDistance <= 1.5) return 0f
            return player.fallDistance.toFloat().coerceAtMost(20f) * 0.5f * strength(oil)
        }
        return (damage(oil) ?: 0) * 0.5f * strength(oil)
    }

    private fun canStrike(target: LivingEntity, source: DamageSource): Boolean {
        val world = target.level() as? ServerLevel ?: return false
        if (!world.isThundering || !world.canSeeSky(target.blockPosition())) return false
        return config.oilPvp.get() || world.players().none { it !== source.entity && it.distanceToSqr(target) < 36.0 }
    }

    fun hit(target: LivingEntity, source: DamageSource) {
        if (target.level().isClientSide) return
        val oil = active(target, source) ?: return
        val extraDamage = damage(oil)
        when {
            oil.effect.path in tridentOils || oil.effect.path == "echo" || oil.effect.path == "rejuvenating" -> return
            oil.effect.path == "fortune" -> if (target.isAlive) return
            oil.effect.path == "gravity" -> if (bonus(target, source) <= 0f) return
            oil.effect.path == "sundering" -> if (target.armorValue <= 0) return
            oil.effect.path == "stormcaller" -> {
                val world = target.level() as? ServerLevel ?: return
                if (!canStrike(target, source)) return
                val bolt = LightningBolt(EntityTypes.LIGHTNING_BOLT, world)
                bolt.setPos(target.x, target.y, target.z)
                bolt.cause = source.entity as? ServerPlayer
                if (!world.addFreshEntity(bolt)) return
            }
            oil.effect.path == "repulsion" || oil.effect.path == "concussive" -> {
                val attacker = source.directEntity ?: return
                val push = if (attacker is AbstractArrow) attacker.deltaMovement else target.position().subtract(attacker.position())
                target.knockback(0.5 * strength(oil), -push.x, -push.z, source, 1f)
            }
            extraDamage != null -> if (extraDamage == 0) return
            oil.effect == fire || oil.effect == arrowFire -> {
                if (target.fireImmune()) return
                target.igniteForTicks((oil.duration * strength(oil)).coerceAtMost(72000))
            }
            oil.effect.path != "penetrating_arrow" -> {
                val type = BuiltInRegistries.MOB_EFFECT.get(oil.effect).orElse(null) ?: return
                if (!target.addEffect(MobEffectInstance(type, oil.duration, strength(oil) - 1), source.entity)) return
            }
        }
        val arrow = source.directEntity as? AbstractArrow
        if (arrow != null) {
            clearArrow(arrow)
        } else {
            val player = source.directEntity as ServerPlayer
            lastHit[player] = player.level().gameTime
            spend(player.mainHandItem, oil)
        }
    }
}

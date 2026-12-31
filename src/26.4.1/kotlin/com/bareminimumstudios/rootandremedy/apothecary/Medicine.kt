package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.itemProperties
import com.bareminimumstudios.rootandremedy.remedyId
import com.bareminimumstudios.rootandremedy.station.RemedyDisplay
import com.bareminimumstudios.rootandremedy.station.RemedyDisplayBlock
import com.bareminimumstudios.rootandremedy.station.StationInputs
import java.util.function.Consumer
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Prediction
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ClickAction
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUseAnimation
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.Items
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.TooltipDisplay
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level

class Medicine(val kind: String, block: RemedyDisplayBlock) : BlockItem(block, itemProperties(kind).stacksTo(8)) {

    override fun overrideStackedOnOther(stack: ItemStack, slot: Slot, action: ClickAction, player: Player): Boolean {
        if (kind != "oil" || action != ClickAction.SECONDARY || player.isSpectator ||
            slot.container !== player.inventory || !slot.mayPickup(player) || !slot.mayPlace(slot.item)) return false
        return WeaponOils.fromCursor(player, stack, slot)
    }

    override fun useOn(context: UseOnContext): InteractionResult {
        if (!context.isSecondaryUseActive || context.hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS
        val player = context.player ?: return InteractionResult.FAIL
        val level = context.level
        val pos = context.clickedPos
        if (!player.mayBuild() || player.isSpectator || !level.mayInteract(player, pos) ||
            !player.isWithinBlockInteractionRange(pos, 0.0)) return InteractionResult.FAIL
        if (level.getBlockState(pos).block !is RemedyDisplayBlock) return super.useOn(context)
        val display = level.getBlockEntity(pos) as? RemedyDisplay ?: return InteractionResult.FAIL
        if (display.blockState.block != block || display.count >= 3) return InteractionResult.FAIL
        if (level is ServerLevel) display.add(level, player)
        return InteractionResult.SUCCESS
    }

    override fun getName(stack: ItemStack): Component {
        stack.get(RemedyComponents.honey)?.let { return Component.translatableWithFallback(it.toLanguageKey("honey"), it.path) }
        val batch = stack.get(RemedyComponents.batch) ?: return super.getName(stack)
        if (kind == "spirit") return super.getName(stack)
        if (kind == "infusion") return Component.translatable("item.rootandremedy.unfinished", name(batch.recipe))
        return name(batch.recipe)
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, display: TooltipDisplay, lines: Consumer<Component>, flag: TooltipFlag) {
        if (RootAndRemedy.config.layeredTooltips.get()) return
        lines.accept(Component.translatable("tooltip.rootandremedy.place_remedy").withStyle(ChatFormatting.GRAY))
        val batch = stack.get(RemedyComponents.batch) ?: return
        lines.accept(Component.translatable("tooltip.rootandremedy.quality",
            Component.translatable("quality.rootandremedy.${batch.quality.ordinal}"), batch.accuracy)
            .withStyle(ChatFormatting.GOLD))
        if (kind == "oil") stack.get(RemedyComponents.coating)?.let { oil ->
            WeaponOils.describe(oil)?.let { lines.accept(it.copy().withStyle(ChatFormatting.AQUA)) }
            lines.accept(Component.translatable("oil.rootandremedy." + WeaponOils.hint(oil)).withStyle(ChatFormatting.GRAY))
        }
        if (kind == "infusion") lines.accept(Component.translatable("tooltip.rootandremedy.distill"))
        if (kind == "medicinal_tea" && !stack.has(RemedyComponents.dose)) {
            lines.accept(Component.translatable("tea.rootandremedy.plain").withStyle(ChatFormatting.GRAY))
        }
        val dose = stack.get(RemedyComponents.dose) ?: return
        stack.get(RemedyComponents.secondary)?.let {
            lines.accept(Component.translatable("tooltip.rootandremedy.duration",
                Component.translatable(it.toLanguageKey("effect")), 1, (dose.duration / 2).coerceAtLeast(1) / 20f)
                .withStyle(ChatFormatting.AQUA))
        }
        val effect = Component.translatable(dose.effect.toLanguageKey("effect"))
        lines.accept(when {
            kind == "antidote" -> Component.translatable("tooltip.rootandremedy.cleanse", effect)
            dose.healing > 0 -> Component.translatable("tooltip.rootandremedy.healing", dose.healing)
            dose.duration == 0 -> Component.translatable("tooltip.rootandremedy.instant", effect, dose.amplifier + 1)
            else -> Component.translatable("tooltip.rootandremedy.duration", effect, dose.amplifier + 1, dose.duration / 20f)
        }.withStyle(ChatFormatting.AQUA))
    }

    override fun getUseDuration(stack: ItemStack, entity: LivingEntity) = 32
    override fun getUseAnimation(stack: ItemStack) = if (kind == "salve") ItemUseAnimation.BRUSH else ItemUseAnimation.DRINK

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        val stack = player.getItemInHand(hand)
        if (kind == "oil" && hand == InteractionHand.MAIN_HAND) return WeaponOils.apply(player, stack)
        if (kind == "medicinal_tea" && stack.has(RemedyComponents.batch) && !stack.has(RemedyComponents.dose)) {
            return ItemUtils.startUsingInstantly(level, player, hand)
        }
        if (kind !in medicines || !stack.has(RemedyComponents.dose) || !stack.has(RemedyComponents.batch)) {
            return InteractionResult.FAIL
        }
        if (level is ServerLevel && coolingDown(player, level)) return InteractionResult.FAIL
        return ItemUtils.startUsingInstantly(level, player, hand)
    }

    private fun showCooldown(player: Player, ticks: Int) {
        medicines.forEach { player.cooldowns.addCooldown(item(it).defaultInstance, ticks) }
    }

    // Vanilla item cooldowns belong to the player entity and disappear on reconnect.
    private fun coolingDown(player: Player, level: ServerLevel): Boolean {
        if (player.cooldowns.isOnCooldown(defaultInstance)) return true
        val remaining = ApothecaryProgress.get(level.server).cooldown(player.uuid, level.gameTime)
        if (remaining == 0) return false
        showCooldown(player, remaining)
        return true
    }

    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        if (level !is ServerLevel || entity !is Player || kind !in medicines) return stack
        if (kind == "medicinal_tea" && stack.has(RemedyComponents.batch) && !stack.has(RemedyComponents.dose)) {
            return emptyBottle(stack, entity)
        }
        if (coolingDown(entity, level)) return stack
        val dose = stack.get(RemedyComponents.dose) ?: return stack
        val batch = stack.get(RemedyComponents.batch) ?: return stack
        if (batch.quality == Quality.RUINED) return stack
        val effect = BuiltInRegistries.MOB_EFFECT.get(dose.effect).orElse(null) ?: return stack
        when {
            kind == "antidote" -> if (!entity.removeEffect(effect)) return stack
            dose.healing > 0 && effect == MobEffects.INSTANT_HEALTH -> {
                if (entity.isInvertedHealAndHarm) entity.hurt(entity.damageSources().magic(), dose.healing)
                else entity.heal(dose.healing)
            }
            dose.healing != 0f || effect == MobEffects.INSTANT_HEALTH -> return stack
            effect.value().isInstantaneous -> effect.value().applyInstantaneousEffect(
                level, entity, entity, entity, dose.amplifier, batch.quality.instantPotency
            )
            dose.duration > 0 -> entity.addEffect(MobEffectInstance(effect, dose.duration, dose.amplifier))
            else -> return stack
        }
        if (kind == "tincture" && dose.duration > 0) {
            stack.get(RemedyComponents.secondary)?.let { id ->
                BuiltInRegistries.MOB_EFFECT.get(id).ifPresent {
                    entity.addEffect(MobEffectInstance(it, (dose.duration / 2).coerceAtLeast(1), 0))
                }
            }
        }
        val cooldown = RootAndRemedy.config.cooldownTicks()
        if (cooldown > 0) {
            ApothecaryProgress.get(level.server).startCooldown(entity.uuid, level.gameTime, cooldown)
            showCooldown(entity, cooldown)
        }
        return emptyBottle(stack, entity)
    }

    private fun emptyBottle(stack: ItemStack, entity: Player): ItemStack {
        if (entity.isCreative) return stack
        stack.shrink(1)
        val bottle = ItemStack(Items.GLASS_BOTTLE)
        if (stack.isEmpty) return bottle
        entity.inventory.placeItemBackInInventory(bottle, Prediction.SERVER_ONLY)
        return stack
    }

    companion object {
        val medicines = listOf("tonic", "antidote", "salve", "tincture", "medicinal_tea")
        val kinds = medicines + listOf("spirit", "infusion", "oil", "honey_jar")
        fun item(kind: String): Item = BuiltInRegistries.ITEM.getValue(remedyId(kind))
        fun isHoney(stack: ItemStack) = StationInputs.honeyReturn(stack) != null ||
            (stack.`is`(item("honey_jar")) && stack.has(RemedyComponents.honey))

        fun name(id: Identifier) = Component.translatableWithFallback(id.toLanguageKey("brew"), id.path)
        fun tint(stack: ItemStack, layer: Int): Int {
            if (stack.`is`(item("medicinal_tea")) && layer == 0) return -1
            if (layer !in 0..4) return -1
            val color = stack.get(RemedyComponents.batch)?.color
                ?: stack.get(DataComponents.DYED_COLOR)?.rgb ?: 0xafa77b
            return Vessel.liquidTint(color, layer)
        }
    }
}

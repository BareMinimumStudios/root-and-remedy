package com.bareminimumstudios.rootandremedy.apothecary

import com.bareminimumstudios.rootandremedy.RootAndRemedy
import com.bareminimumstudios.rootandremedy.remedyId
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.ItemUtils
import net.minecraft.world.item.Items
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.UseAnim
import net.minecraft.world.level.Level

class Medicine(val kind: String) : Item(Properties().stacksTo(8)) {
    override fun getName(stack: ItemStack): Component {
        stack.get(RemedyComponents.honey)?.let { return Component.translatableWithFallback(it.toLanguageKey("honey"), it.path) }
        val batch = stack.get(RemedyComponents.batch) ?: return super.getName(stack)
        if (kind == "spirit") return super.getName(stack)
        if (kind == "infusion") return Component.translatable("item.rootandremedy.unfinished", name(batch.recipe))
        return name(batch.recipe)
    }

    override fun appendHoverText(stack: ItemStack, context: TooltipContext, lines: MutableList<Component>, flag: TooltipFlag) {
        val batch = stack.get(RemedyComponents.batch) ?: return
        lines.add(Component.translatable("tooltip.rootandremedy.quality",
            Component.translatable("quality.rootandremedy.${batch.quality.ordinal}"), batch.accuracy)
            .withStyle(ChatFormatting.GOLD))
        if (kind == "infusion") lines.add(Component.translatable("tooltip.rootandremedy.distill"))
        val dose = stack.get(RemedyComponents.dose) ?: return
        val effect = Component.translatable(dose.effect.toLanguageKey("effect"))
        lines.add(when {
            kind == "antidote" -> Component.translatable("tooltip.rootandremedy.cleanse", effect)
            dose.healing > 0 -> Component.translatable("tooltip.rootandremedy.healing", dose.healing)
            else -> Component.translatable("tooltip.rootandremedy.duration", effect, dose.amplifier + 1, dose.duration / 20f)
        }.withStyle(ChatFormatting.AQUA))
    }

    override fun getUseDuration(stack: ItemStack, entity: LivingEntity) = 32
    override fun getUseAnimation(stack: ItemStack) = if (kind == "salve") UseAnim.BRUSH else UseAnim.DRINK

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        val stack = player.getItemInHand(hand)
        if (kind == "oil" && hand == InteractionHand.MAIN_HAND) return WeaponOils.apply(player, stack)
        if (kind !in medicines || !stack.has(RemedyComponents.dose) || !stack.has(RemedyComponents.batch)) {
            return InteractionResultHolder.fail(stack)
        }
        return ItemUtils.startUsingInstantly(level, player, hand)
    }

    override fun finishUsingItem(stack: ItemStack, level: Level, entity: LivingEntity): ItemStack {
        if (level.isClientSide || entity !is Player || kind !in medicines || entity.cooldowns.isOnCooldown(this)) return stack
        val dose = stack.get(RemedyComponents.dose) ?: return stack
        if (stack.get(RemedyComponents.batch)?.quality.let { it == null || it == Quality.RUINED }) return stack
        val effect = BuiltInRegistries.MOB_EFFECT.getHolder(dose.effect).orElse(null) ?: return stack
        when {
            kind == "antidote" -> if (!entity.removeEffect(effect)) return stack
            dose.healing > 0 -> {
                if (entity.isInvertedHealAndHarm) entity.hurt(entity.damageSources().magic(), dose.healing)
                else entity.heal(dose.healing)
            }
            else -> entity.addEffect(MobEffectInstance(effect, dose.duration, dose.amplifier))
        }
        val cooldown = RootAndRemedy.config.medicineCooldown.get()
        if (cooldown > 0) medicines.forEach { entity.cooldowns.addCooldown(item(it), cooldown) }
        if (entity.isCreative) return stack
        stack.shrink(1)
        val bottle = ItemStack(Items.GLASS_BOTTLE)
        if (stack.isEmpty) return bottle
        entity.inventory.placeItemBackInInventory(bottle)
        return stack
    }

    companion object {
        val medicines = listOf("tonic", "antidote", "salve", "tincture")
        val kinds = medicines + listOf("spirit", "infusion", "oil", "honey_jar")
        fun item(kind: String): Item = BuiltInRegistries.ITEM.get(remedyId(kind))
        fun isHoney(stack: ItemStack) = stack.`is`(Items.HONEY_BOTTLE) ||
            (stack.`is`(item("honey_jar")) && stack.has(RemedyComponents.honey))

        fun name(id: ResourceLocation) = Component.translatableWithFallback(id.toLanguageKey("brew"), id.path)
        fun tint(stack: ItemStack, layer: Int): Int =
            if (layer == 0) (stack.get(RemedyComponents.batch)?.color
                ?: stack.get(DataComponents.DYED_COLOR)?.rgb ?: 0xafa77b) or -0x1000000 else -1
    }
}

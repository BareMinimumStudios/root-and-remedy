package com.bareminimumstudios.rootandremedy.mixin;

import com.bareminimumstudios.rootandremedy.RootAndRemedy;
import com.bareminimumstudios.rootandremedy.RootAndRemedyKt;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// A Kotlin companion would add an unsupported static field to this mixin.
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentPoolMixin {
    @Inject(method = "getAvailableEnchantmentResults", at = @At("RETURN"), cancellable = true)
    private static void remedyFilter(int level, ItemStack stack, boolean treasure,
                                     CallbackInfoReturnable<List<EnchantmentInstance>> result) {
        if (!RootAndRemedy.INSTANCE.getRestrictEnchantments()) return;
        var restricted = TagKey.create(Registries.ENCHANTMENT, RootAndRemedyKt.remedyId("restricted_enchantments"));
        var allowed = new ArrayList<>(result.getReturnValue());
        allowed.removeIf(entry -> BuiltInRegistries.ENCHANTMENT.wrapAsHolder(entry.enchantment).is(restricted));
        result.setReturnValue(allowed);
    }
}

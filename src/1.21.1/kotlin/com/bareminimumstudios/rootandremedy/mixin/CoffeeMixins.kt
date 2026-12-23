package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.compat.CoffeeBeans
import com.llamalad7.mixinextras.injector.ModifyExpressionValue
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.trading.MerchantOffer
import net.minecraft.world.level.WorldGenLevel
import net.minecraft.world.level.chunk.ChunkGenerator
import net.minecraft.world.level.levelgen.placement.PlacedFeature
import net.minecraft.world.level.storage.loot.entries.LootItem
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable

// Use the same item for the preview and the purchased stack without rewriting saved offers.
@Mixin(MerchantOffer::class)
abstract class CoffeeTradeMixin {
    @ModifyReturnValue(method = ["getResult", "assemble"], at = [At("RETURN")])
    private fun remedyBeanOffer(stack: ItemStack) = CoffeeBeans.output(stack)
}

@Mixin(LootItem::class)
abstract class CoffeeLootMixin {
    // Replace the initial stack before the table applies counts, fortune or components.
    @ModifyExpressionValue(method = ["createItemStack"], at = [At(value = "NEW", target = "net/minecraft/world/item/ItemStack")])
    private fun remedyBeanDrop(stack: ItemStack) = CoffeeBeans.output(stack)
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(PlacedFeature::class)
abstract class CoffeePatchMixin {
    @Inject(method = ["placeWithBiomeCheck"], at = [At("HEAD")], cancellable = true)
    private fun remedyCoffeePatch(
        level: WorldGenLevel, generator: ChunkGenerator, random: RandomSource, pos: BlockPos,
        result: CallbackInfoReturnable<Boolean>
    ) {
        val id = (this as PlacedFeature).feature().unwrapKey().orElse(null)?.location() ?: return
        if (CoffeeBeans.replacesPatch(id)) result.returnValue = false
    }
}

@Suppress("CAST_NEVER_SUCCEEDS")
@Mixin(CreativeModeTab::class)
abstract class CoffeeTabMixin {
    @Inject(method = ["buildContents"], at = [At("RETURN")])
    private fun remedyBeans(parameters: CreativeModeTab.ItemDisplayParameters, info: CallbackInfo) {
        val tab = this as CreativeModeTab
        tab.displayItems.removeIf(CoffeeBeans::hidden)
        tab.searchTabDisplayItems.removeIf(CoffeeBeans::hidden)
    }
}

package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.client.HiveRenderer
import com.bareminimumstudios.rootandremedy.station.PreparationStations
import com.bareminimumstudios.rootandremedy.station.PairedStation
import net.minecraft.world.item.BlockItem
import org.spongepowered.asm.mixin.Unique
import com.bareminimumstudios.rootandremedy.client.PreparedIngredients
import com.bareminimumstudios.rootandremedy.client.PreparedModel
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.client.color.item.ItemColors
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.entity.ItemRenderer
import net.minecraft.client.renderer.texture.SpriteContents
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import org.spongepowered.asm.mixin.Final
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.Shadow
import org.spongepowered.asm.mixin.gen.Accessor
import org.spongepowered.asm.mixin.injection.At
import org.spongepowered.asm.mixin.injection.Inject
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo

@Mixin(SpriteContents::class)
interface SpritePixels {
    @Accessor("originalImage")
    fun remedyPixels(): NativeImage
}

@Mixin(ItemRenderer::class)
abstract class PreparedModelMixin {
    @Shadow @Final private lateinit var itemColors: ItemColors

    @ModifyReturnValue(method = ["getModel"], at = [At("RETURN")])
    private fun remedyResult(original: BakedModel, stack: ItemStack): BakedModel =
        PreparedIngredients.resolve(stack, original, itemColors)

    @Inject(method = ["render"], at = [At("HEAD")], cancellable = true)
    private fun remedyDraw(
        stack: ItemStack, context: ItemDisplayContext, left: Boolean, pose: PoseStack,
        buffers: MultiBufferSource, light: Int, overlay: Int, model: BakedModel, callback: CallbackInfo
    ) {
        if (model is PreparedModel) {
            model.draw(stack, context, left, pose, buffers, light, overlay)
            callback.cancel()
        }
    }

    @Unique private val remedyHiveRenderer = HiveRenderer()

    @Inject(method = ["render"], at = [At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", shift = At.Shift.AFTER)])
    private fun remedyHive(
        stack: ItemStack, context: ItemDisplayContext, left: Boolean, pose: PoseStack,
        buffers: MultiBufferSource, light: Int, overlay: Int, model: BakedModel, callback: CallbackInfo
    ) {
        val block = (stack.item as? BlockItem)?.block as? PairedStation ?: return
        val wooden = block === PreparationStations.block("wooden_hive")
        if (wooden || block === PreparationStations.block("birch_hive") || block === PreparationStations.block("mushroom_log_hive"))
            remedyHiveRenderer.renderItem(wooden, pose, buffers, light, overlay)
    }

    @Inject(method = ["onResourceManagerReload"], at = [At("HEAD")])
    private fun remedyReload(callback: CallbackInfo) = PreparedIngredients.reset()
}

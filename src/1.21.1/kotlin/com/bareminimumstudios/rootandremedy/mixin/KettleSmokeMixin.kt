package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.station.KettleBlock
import com.llamalad7.mixinextras.injector.ModifyReturnValue
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.CampfireBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

@Mixin(CampfireBlock::class)
abstract class KettleSmokeMixin {
    // The client ticker only emits campfire particles. Leave cooking on the server untouched.
    @ModifyReturnValue(method = ["getTicker"], at = [At("RETURN")])
    private fun kettleHeat(original: BlockEntityTicker<BlockEntity>?, level: Level): BlockEntityTicker<BlockEntity>? {
        if (original == null || !level.isClientSide) return original
        return BlockEntityTicker { world, pos, state, fire ->
            if (world.getBlockState(pos.above()).block !is KettleBlock) original.tick(world, pos, state, fire)
        }
    }
}

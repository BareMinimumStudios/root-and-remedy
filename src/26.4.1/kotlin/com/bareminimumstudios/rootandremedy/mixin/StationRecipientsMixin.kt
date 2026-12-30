package com.bareminimumstudios.rootandremedy.mixin

import com.bareminimumstudios.rootandremedy.MOD_ID
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
import com.pockyl.diegesis.api.station.StationContext
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.At

/** A player can leave synchronously while Diegesis sends to users or observers. */
@Mixin(targets = ["com.pockyl.diegesis.impl.server.ActiveStation"], remap = false)
abstract class StationRecipientsMixin {
    @WrapOperation(
        method = ["forEachRecipient"],
        at = [At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;")],
        require = 0, remap = false
    )
    private fun remedyRecipients(players: List<*>, original: Operation<Iterator<*>>): Iterator<*> {
        if (players.isEmpty() || (this as StationContext).type().id().namespace != MOD_ID) {
            return original.call(players)
        }
        return original.call(players.toList())
    }
}

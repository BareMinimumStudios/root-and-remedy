package com.bareminimumstudios.rootandremedy

import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.mojang.brigadier.CommandDispatcher
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component

object RemedyCommands {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(Commands.literal(MOD_ID)
            .then(Commands.literal("mastery").executes { context ->
                val source = context.source
                val player = source.playerOrException
                val data = ApothecaryProgress.get(source.server)
                val level = data.level(player.uuid)
                source.sendSuccess({
                    Component.translatable("command.rootandremedy.mastery", level,
                        data.experience(player.uuid), data.remaining(player.uuid))
                }, false)
                level
            }))
    }
}

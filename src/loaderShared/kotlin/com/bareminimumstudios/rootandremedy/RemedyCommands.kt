package com.bareminimumstudios.rootandremedy

import com.bareminimumstudios.rootandremedy.apothecary.ApothecaryProgress
import com.bareminimumstudios.rootandremedy.apothecary.BrewRecipe
import com.bareminimumstudios.rootandremedy.apothecary.Mastery
import com.bareminimumstudios.rootandremedy.apothecary.Medicine
import com.bareminimumstudios.rootandremedy.station.TeaBlend
import com.bareminimumstudios.rootandremedy.compat.viewer.GuidePayload
import com.mojang.brigadier.CommandDispatcher
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.commands.SharedSuggestionProvider
import net.minecraft.commands.arguments.ResourceLocationArgument
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentUtils
import net.minecraft.resources.ResourceLocation

object RemedyCommands {
    private fun guide(id: ResourceLocation, recipe: BrewRecipe) =
        Component.translatable("brew.rootandremedy.guide", Medicine.name(id), recipe.mastery, recipe.yield, recipe.maxBatch)

    private fun recipeLink(id: ResourceLocation) =
        ClickEvent(ClickEvent.Action.RUN_COMMAND, "/$MOD_ID recipes $id")

    fun register(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(Commands.literal(MOD_ID)
            .then(Commands.literal("give").requires { it.hasPermission(2) }
                .then(Commands.argument("entry", ResourceLocationArgument.id())
                    .suggests { _, builder ->
                        SharedSuggestionProvider.suggestResource(GuidePayload.create().flatMap { it.pages }.map { it.id }, builder)
                    }
                    .executes { context ->
                        val id = ResourceLocationArgument.getId(context, "entry")
                        val page = GuidePayload.create().asSequence().flatMap { it.pages }.firstOrNull { it.id == id }
                        if (page == null) {
                            context.source.sendFailure(Component.translatable("brew.rootandremedy.missing"))
                            return@executes 0
                        }
                        context.source.playerOrException.inventory.placeItemBackInInventory(page.stack.copyWithCount(1))
                        1
                    }))
            .then(Commands.literal("tea").executes { context ->
                val lines = TeaBlend.recipes.mapNotNull { (id, blend) -> blend.guide(id) }
                lines.forEach { line -> context.source.sendSuccess({ line }, false) }
                lines.size
            })
            .then(Commands.literal("recipes").executes { context ->
                for ((id, recipe) in BrewRecipe.recipes.entries.sortedBy { it.value.mastery }) {
                    context.source.sendSuccess({ guide(id, recipe).withStyle {
                        it.withClickEvent(recipeLink(id))
                    } }, false)
                }
                BrewRecipe.recipes.size
            }.then(Commands.argument("recipe", ResourceLocationArgument.id())
                .suggests { _, builder -> SharedSuggestionProvider.suggestResource(BrewRecipe.recipes.keys, builder) }
                .executes { context ->
                    val id = ResourceLocationArgument.getId(context, "recipe")
                    val recipe = BrewRecipe.recipes[id]
                    if (recipe == null) {
                        context.source.sendFailure(Component.translatable("brew.rootandremedy.missing"))
                        return@executes 0
                    }
                    context.source.sendSuccess({ guide(id, recipe) }, false)
                    if (recipe.kind == "medicinal_tea") {
                        context.source.sendSuccess({ Component.translatable("guide.rootandremedy.refined") }, false)
                    }
                    if (recipe.kind == "beeswax" || recipe.kind == "pressed_oil") {
                        val key = if (recipe.kind == "beeswax") "wax" else "press"
                        context.source.sendSuccess({ Component.translatable("work.rootandremedy.$key") }, false)
                    }
                    for (addition in recipe.additions) {
                        context.source.sendSuccess({ addition.instructions() }, false)
                    }
                    recipe.distillation?.let { cuts ->
                        context.source.sendSuccess({ Component.translatable("guide.rootandremedy.cuts",
                            cuts.start / 20f, cuts.end / 20f, cuts.window / 20f) }, false)
                    }
                    1
                }))
            .then(Commands.literal("mastery").executes { context ->
                val source = context.source
                val player = source.playerOrException
                val data = ApothecaryProgress.get(source.server)
                val level = data.level(player.uuid)
                if (level == Mastery.MAX_LEVEL) {
                    source.sendSuccess({ Component.translatable("command.rootandremedy.master", level) }, false)
                    return@executes level
                }
                source.sendSuccess({
                    Component.translatable("command.rootandremedy.mastery", level,
                        data.experience(player.uuid), data.remaining(player.uuid))
                }, false)
                val recipes = BrewRecipe.recipes
                val next = recipes.values.map { it.mastery }.filter { it > level }.minOrNull()
                if (next != null) {
                    val ids = recipes.filterValues { it.mastery == next }.keys
                    val names = ComponentUtils.formatList(ids) { id ->
                        Medicine.name(id).withStyle { it.withClickEvent(recipeLink(id)).withUnderlined(true) }
                    }
                    source.sendSuccess({ Component.translatable("command.rootandremedy.next", next, names) }, false)
                }
                level
            }))
    }
}

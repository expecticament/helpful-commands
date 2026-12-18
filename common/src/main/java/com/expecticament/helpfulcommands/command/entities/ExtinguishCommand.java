package com.expecticament.helpfulcommands.command.entities;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public final class ExtinguishCommand extends BaseCommand {
    private static final PermissionCheck EXTINGUISH = HcPermissions.require(
            "command.extinguish",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck EXTINGUISH_OTHERS = HcPermissions.require(
            "command.extinguish.others",
            PermissionLevel.GAMEMASTERS
    );

    public ExtinguishCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, EXTINGUISH);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ExtinguishCommand::executeSelf)
                .then(Commands.argument("targets", EntityArgument.entities())
                        .requires(Commands.hasPermission(EXTINGUISH_OTHERS))
                        .executes(ctx -> executeOthers(
                                ctx,
                                EntityArgument.getEntities(ctx, "targets"))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        if (!extinguish(player)) {
            return 0;
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.extinguish.self"),
                true
        );

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Collection<? extends Entity> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx);
        }

        CommandFeedback<Entity, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.extinguish",
                StyleColor.AFFECTED_POSITIVE
        );

        for (Entity target : targets) {
            if (extinguish(target)) {
                feedback.track(target);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        Entity target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.entity(source, target))
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES));

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static boolean extinguish(@NotNull Entity entity) {
        if (!(entity.isAlive() && entity.isOnFire())) {
            return false;
        }

        entity.extinguishFire();

        return true;
    }
}

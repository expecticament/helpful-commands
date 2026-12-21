package com.expecticament.helpfulcommands.command.entities;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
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
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public final class CoordsCommand extends BaseCommand {
    private static final PermissionCheck COORDS = HcPermissions.require(
            "command.coords",
            PermissionLevel.ALL
    );
    private static final PermissionCheck COORDS_SHARE = HcPermissions.require(
            "command.coords.share",
            PermissionLevel.ALL
    );
    private static final PermissionCheck COORDS_QUERY_OTHER = HcPermissions.require(
            "command.coords.query.other",
            PermissionLevel.GAMEMASTERS
    );

    public CoordsCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, COORDS);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(CoordsCommand::querySelf)
                .then(Commands.literal("share")
                        .requires(Commands.hasPermission(COORDS_SHARE))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(ctx -> share(
                                        ctx,
                                        EntityArgument.getPlayers(ctx, "targets")
                                ))
                        )
                )
                .then(Commands.literal("query")
                        .executes(CoordsCommand::querySelf)
                        .then(Commands.argument("target", EntityArgument.player())
                                .requires(Commands.hasPermission(COORDS_QUERY_OTHER))
                                .executes(ctx -> queryOther(
                                        ctx,
                                        EntityArgument.getPlayer(ctx, "target")
                                ))
                        )
                );
    }

    private static int querySelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        Component location = Components.location(source, player.position(), player.level().dimension());

        source.sendSuccess(() -> new ComponentBuilder(source)
                        .appendTranslatable(Constants.MOD_ID + ".commands.coords.self", location)
                        .build(),
                true);

        return Command.SINGLE_SUCCESS;
    }

    private static int queryOther(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull ServerPlayer player
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (player == sourcePlayer) {
            return querySelf(ctx);
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.coords.other",
                Components.player(source, player),
                Components.location(source, player.position(), player.level().dimension())
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int share(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = requirePlayer(source);

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.coords.share",
                StyleColor.BODY
        );

        for (ServerPlayer recipient : targets) {
            if (recipient == sourcePlayer) {
                continue;
            }

            CommandSourceStack recipientSource = recipient.createCommandSourceStack();
            Component location = Components.location(recipientSource, sourcePlayer.position(), sourcePlayer.level().dimension());
            Component sourceName = Components.player(recipientSource, sourcePlayer);

            recipient.sendSystemMessage(new ComponentBuilder(recipient)
                    .appendTranslatable(Constants.MOD_ID + ".commands.coords.share.affected", sourceName, location)
                    .build());
            feedback.trackSilently(recipient);
        }

        if (feedback.isEmpty()) {
            throw TARGET_MUST_BE_OTHER_PLAYER.create(source);
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.player(source, target))
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES));

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }
}

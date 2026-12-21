package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestManager;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.teleport.TeleportPermissions;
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
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class TeleportResponseCommand extends BaseCommand {
    public TeleportResponseCommand(@NotNull HcCommand command) {
        super(command, TeleportPermissions.RESPOND);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(ctx, null))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> execute(
                                ctx,
                                EntityArgument.getPlayer(ctx, "player")
                        ))
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable ServerPlayer player
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer recipient = requirePlayer(source);
        TeleportRequestManager manager = HelpfulCommands.api().getTeleportRequestManager();
        ServerPlayer sender = player != null ? player : requireSingleSender(source, manager, recipient);

        boolean accept = getHcCommand() == HcCommand.TPACCEPT;
        TeleportRequestExceptions.requireSuccess(
                source,
                accept
                        ? manager.acceptRequest(sender.getUUID(), recipient.getUUID())
                        : manager.denyRequest(sender.getUUID(), recipient.getUUID()),
                recipient,
                0
        );

        String key = Constants.MOD_ID + ".commands." + getHcCommand().getName();
        sender.sendSystemMessage(new ComponentBuilder(sender)
                .appendTranslatable(
                        key + ".affected",
                        Components.colorStyle(accept ? StyleColor.AFFECTED_POSITIVE : StyleColor.AFFECTED_NEGATIVE),
                        Components.player(sender.createCommandSourceStack(), recipient)
                )
                .build());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                key + ".self",
                Components.player(source, sender)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull ServerPlayer requireSingleSender(
            @NotNull CommandSourceStack source,
            @NotNull TeleportRequestManager manager,
            @NotNull ServerPlayer recipient
    ) throws CommandSyntaxException {
        List<HcTeleportRequest> requests = manager.getIncomingRequests(recipient.getUUID());
        if (requests.isEmpty()) {
            throw TeleportRequestExceptions.NOT_FOUND.create(source);
        }
        if (requests.size() > 1) {
            throw TeleportRequestExceptions.MULTIPLE.create(source);
        }

        ServerPlayer sender = source.getServer().getPlayerList().getPlayer(requests.getFirst().getSender());
        if (sender == null) {
            throw TeleportRequestExceptions.NOT_FOUND.create(source);
        }
        
        return sender;
    }
}

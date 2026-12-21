package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.teleport.TeleportPermissions;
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
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public final class TeleportRequestCommand extends BaseCommand {
    private final TeleportRequestType type;

    public TeleportRequestCommand(@NotNull HcCommand command, @NotNull TeleportRequestType type) {
        super(command, type == TeleportRequestType.TPA ? TeleportPermissions.TPA : TeleportPermissions.TPAHERE);
        this.type = type;
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder.then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> execute(ctx, ""))
                .then(Commands.argument("comment", StringArgument.greedyString())
                        .executes(ctx -> execute(
                                ctx,
                                StringArgument.getString(ctx, "comment")
                        ))
                )
        );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String comment
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sender = requirePlayer(source);
        ServerPlayer recipient = EntityArgument.getPlayer(ctx, "player");
        TeleportRequestExceptions.requireSuccess(
                source,
                HelpfulCommands.api().getTeleportRequestManager().sendRequest(
                        sender,
                        recipient,
                        type,
                        comment
                ),
                recipient,
                0 // TODO: read actual cooldown
        );

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands." + getHcCommand().getName(),
                Components.player(source, recipient)
        ), false);

        return Command.SINGLE_SUCCESS;
    }
}

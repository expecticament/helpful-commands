package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import com.expecticament.helpfulcommands.api.teleport.error.TeleportRequestError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.BaseCommand;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import org.jetbrains.annotations.NotNull;

public final class TpcancelCommand extends BaseCommand {
    public TpcancelCommand(@NotNull HcCommand command) {
        super(command, PermissionCheck.AlwaysPass.INSTANCE);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder.executes(TpcancelCommand::execute);
    }

    private static int execute(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sender = requirePlayer(source);

        Result<HcTeleportRequest, TeleportRequestError> result =
                HelpfulCommands.api().getTeleportRequestManager().cancelRequest(sender.getUUID());
        if (result.hasError(TeleportRequestError.NOT_INITIALIZED)) {
            throw TeleportRequestExceptions.NOT_INITIALIZED.create(source);
        }
        if (result.hasError(TeleportRequestError.NOT_FOUND)) {
            throw TeleportRequestExceptions.NOT_FOUND.create(source);
        }

        HcTeleportRequest request = result.getValue();

        ServerPlayer recipient = source.getServer().getPlayerList().getPlayer(request.getRecipient());
        if (recipient != null) {
            recipient.sendSystemMessage(new ComponentBuilder(recipient)
                    .appendTranslatable(
                            Constants.MOD_ID + ".commands.tpcancel.affected",
                            Components.colorStyle(StyleColor.AFFECTED_NEUTRAL),
                            Components.player(recipient.createCommandSourceStack(), sender)
                    )
                    .build());
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.tpcancel.self"
        ), true);

        return Command.SINGLE_SUCCESS;
    }
}

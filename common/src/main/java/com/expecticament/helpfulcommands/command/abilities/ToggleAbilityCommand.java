package com.expecticament.helpfulcommands.command.abilities;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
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
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

public abstract class ToggleAbilityCommand extends BaseCommand {
    private final PermissionCheck othersPermission;

    protected ToggleAbilityCommand(
            @NotNull HcCommand hcCommand,
            @NotNull PermissionCheck permission,
            @NotNull PermissionCheck othersPermission
    ) {
        this.othersPermission = othersPermission;
        super(hcCommand, permission);
    }

    protected abstract boolean isEnabled(@NotNull ServerPlayer player);

    protected abstract boolean apply(@NotNull ServerPlayer player, boolean enabled);

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> executeSelf(ctx, null))
                .then(Commands.argument("state", BooleanArgument.bool())
                        .executes(ctx -> executeSelf(
                                ctx,
                                BooleanArgument.getBool(ctx, "state"))
                        )
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(othersPermission))
                                .executes(ctx -> executeOthers(
                                        ctx,
                                        BooleanArgument.getBool(ctx, "state"),
                                        EntityArgument.getPlayers(ctx, "targets"))
                                )
                        )
                );
    }

    private int executeSelf(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable Boolean state
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        boolean enabled = state != null ? state : !isEnabled(player);
        if (!apply(player, enabled)) {
            return 0;
        }

        String key = getTranslationKey() + "." + enabled + ".self";
        source.sendSuccess(() -> CommandFeedback.successMessage(source, key), true);

        return Command.SINGLE_SUCCESS;
    }

    private int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            boolean state,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, state);
        }

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                getTranslationKey() + "." + state,
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            if (apply(target, state)) {
                feedback.track(target);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.player(source, target))
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES));

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private @NotNull String getTranslationKey() {
        return Constants.MOD_ID + ".commands." + getHcCommand().getName();
    }
}

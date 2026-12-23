package com.expecticament.helpfulcommands.command.entities;

import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class GmCommand extends BaseCommand {
    private static final PermissionRequirement GM =
            new PermissionRequirement("command.gm", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_A =
            new PermissionRequirement("command.gm.a", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_A_OTHERS =
            new PermissionRequirement("command.gm.a.others", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_C =
            new PermissionRequirement("command.gm.c", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_C_OTHERS =
            new PermissionRequirement("command.gm.c.others", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_S =
            new PermissionRequirement("command.gm.s", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_S_OTHERS =
            new PermissionRequirement("command.gm.s.others", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_SP =
            new PermissionRequirement("command.gm.sp", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GM_SP_OTHERS =
            new PermissionRequirement("command.gm.sp.others", PermissionLevel.GAMEMASTERS);

    public GmCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, GM);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(gameModeBranch("a", GameType.ADVENTURE, GM_A, GM_A_OTHERS))
                .then(gameModeBranch("c", GameType.CREATIVE, GM_C, GM_C_OTHERS))
                .then(gameModeBranch("s", GameType.SURVIVAL, GM_S, GM_S_OTHERS))
                .then(gameModeBranch("sp", GameType.SPECTATOR, GM_SP, GM_SP_OTHERS));
    }

    private @NotNull LiteralArgumentBuilder<CommandSourceStack> gameModeBranch(
            @NotNull String literal,
            @NotNull GameType gameType,
            @NotNull PermissionRequirement permission,
            @NotNull PermissionRequirement othersPermission
    ) {
        return Commands.literal(literal)
                .requires(permission.asPredicate())
                .executes(ctx -> execute(
                        ctx,
                        gameType,
                        List.of(requirePlayer(ctx.getSource()))
                ))
                .then(Commands.argument("targets", EntityArgument.players())
                        .requires(othersPermission.asPredicate())
                        .executes(ctx -> execute(
                                ctx,
                                gameType,
                                EntityArgument.getPlayers(ctx, "targets")
                        ))
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull GameType gameType,
            @NotNull Collection<ServerPlayer> targets
    ) {
        CommandSourceStack source = ctx.getSource();

        Component gameModeName = gameModeName(gameType);
        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                getBaseTranslationKey(),
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            if (target.setGameMode(gameType)) {
                feedback.track(target, gameModeName);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.player(source, target), gameModeName)
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), gameModeName);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static @NotNull Component gameModeName(@NotNull GameType gameType) {
        return Component
                .translatable("gameMode." + gameType.getName())
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));
    }
}

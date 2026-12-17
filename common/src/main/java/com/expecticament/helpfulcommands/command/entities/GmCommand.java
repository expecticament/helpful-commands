package com.expecticament.helpfulcommands.command.entities;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Feedback;
import com.expecticament.helpfulcommands.util.GameRulesUtil;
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
import net.minecraft.world.level.GameType;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class GmCommand extends BaseCommand {
    private static final PermissionCheck GM = HcPermissions.require("command.gm", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_A = HcPermissions.require("command.gm.a", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_A_OTHERS = HcPermissions.require("command.gm.a.others", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_C = HcPermissions.require("command.gm.c", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_C_OTHERS = HcPermissions.require("command.gm.c.others", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_S = HcPermissions.require("command.gm.s", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_S_OTHERS = HcPermissions.require("command.gm.s.others", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_SP = HcPermissions.require("command.gm.sp", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck GM_SP_OTHERS = HcPermissions.require("command.gm.sp.others", PermissionLevel.GAMEMASTERS);

    public GmCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, GM);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .then(gameModeBranch("a", GameType.ADVENTURE, GM_A, GM_A_OTHERS))
                .then(gameModeBranch("c", GameType.CREATIVE, GM_C, GM_C_OTHERS))
                .then(gameModeBranch("s", GameType.SURVIVAL, GM_S, GM_S_OTHERS))
                .then(gameModeBranch("sp", GameType.SPECTATOR, GM_SP, GM_SP_OTHERS));
    }

    private @NotNull LiteralArgumentBuilder<CommandSourceStack> gameModeBranch(@NotNull String literal, @NotNull GameType gameType, @NotNull PermissionCheck permission, @NotNull PermissionCheck othersPermission) {
        return Commands.literal(literal)
                .requires(Commands.hasPermission(permission))
                .executes(ctx -> executeSelf(ctx, gameType))
                .then(Commands.argument("targets", EntityArgument.players())
                        .requires(Commands.hasPermission(othersPermission))
                        .executes(ctx -> executeOthers(ctx, gameType, EntityArgument.getPlayers(ctx, "targets")))
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull GameType gameType) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        if (!player.setGameMode(gameType)) {
            return 0;
        }

        Component modeName = gameModeName(gameType);
        source.sendSuccess(() -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.gm.self", modeName), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull GameType gameType, @NotNull Collection<ServerPlayer> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, gameType);
        }

        Component gameModeName = gameModeName(gameType);
        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        List<ServerPlayer> affected = targets.stream()
                .filter(player -> player.setGameMode(gameType))
                .peek(player -> {
                    if (commandFeedback && player != sourcePlayer) {
                        player.sendSystemMessage(new ComponentBuilder(player)
                                .appendTranslatable(Constants.MOD_ID + ".commands.gm.affected", Components.colorStyle(StyleColor.AFFECTED_NEUTRAL), gameModeName)
                                .build());
                    }
                })
                .toList();

        if (affected.isEmpty()) {
            throw EntityArgument.NO_PLAYERS_FOUND.create();
        }

        Component message = affected.size() == 1
                ? Feedback.successMessage(source, Constants.MOD_ID + ".commands.gm.other", gameModeName, Components.player(source, affected.getFirst()))
                : Feedback.successMessage(source, Constants.MOD_ID + ".commands.gm.others", gameModeName, Components.affectedEntitiesNumber(affected));

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static @NotNull Component gameModeName(@NotNull GameType gameType) {
        return Component.translatable("gameMode." + gameType.getName()).setStyle(Components.colorStyle(StyleColor.PRIMARY));
    }
}

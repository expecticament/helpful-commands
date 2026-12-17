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
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodData;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class FeedCommand extends BaseCommand {
    private static final PermissionCheck FEED = HcPermissions.require("command.feed", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck FEED_OTHERS = HcPermissions.require("command.feed.others", PermissionLevel.GAMEMASTERS);

    public FeedCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, FEED);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .executes(FeedCommand::executeSelf)
                .then(Commands.argument("targets", EntityArgument.players())
                        .requires(Commands.hasPermission(FEED_OTHERS))
                        .executes(ctx -> executeOthers(ctx, EntityArgument.getPlayers(ctx, "targets")))
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        ServerPlayer sourcePlayer = requirePlayer(source);

        if (!feed(sourcePlayer)) {
            return 0;
        }

        source.sendSuccess(() -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.feed.self"), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Collection<ServerPlayer> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx);
        }

        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        List<ServerPlayer> affected = targets.stream()
                .filter(FeedCommand::feed)
                .peek(player -> {
                    if (commandFeedback) {
                        if (player != sourcePlayer) {
                            Component message = new ComponentBuilder(player)
                                    .appendTranslatable(Constants.MOD_ID + ".commands.feed.affected", Components.colorStyle(StyleColor.AFFECTED_POSITIVE))
                                    .build();
                            player.sendSystemMessage(message);
                        }
                    }
                })
                .toList();

        if (affected.isEmpty()) {
            throw EntityArgument.NO_PLAYERS_FOUND.create();
        }

        Component message = affected.size() == 1
                ? Feedback.successMessage(source, Constants.MOD_ID + ".commands.feed.other", Components.player(source, affected.getFirst()))
                : Feedback.successMessage(source, Constants.MOD_ID + ".commands.feed.others", Components.affectedEntitiesNumber(affected));

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static boolean feed(@NotNull ServerPlayer player) {
        FoodData foodData = player.getFoodData();

        if (!(player.isAlive() && foodData.needsFood())) {
            return false;
        }

        foodData.setFoodLevel(FoodConstants.MAX_FOOD);
        foodData.setSaturation(FoodConstants.MAX_SATURATION);

        return true;
    }
}

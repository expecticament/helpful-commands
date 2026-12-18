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
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodData;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public final class FeedCommand extends BaseCommand {
    private static final PermissionCheck FEED = HcPermissions.require(
            "command.feed",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck FEED_OTHERS = HcPermissions.require(
            "command.feed.others",
            PermissionLevel.GAMEMASTERS
    );

    public FeedCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, FEED);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(FeedCommand::executeSelf)
                .then(Commands.argument("targets", EntityArgument.players())
                        .requires(Commands.hasPermission(FEED_OTHERS))
                        .executes(ctx -> executeOthers(
                                ctx,
                                EntityArgument.getPlayers(ctx, "targets"))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        ServerPlayer sourcePlayer = requirePlayer(source);

        if (!feed(sourcePlayer)) {
            return 0;
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.feed.self"
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx);
        }

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.feed",
                StyleColor.AFFECTED_POSITIVE
        );

        for (ServerPlayer target : targets) {
            if (feed(target)) {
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

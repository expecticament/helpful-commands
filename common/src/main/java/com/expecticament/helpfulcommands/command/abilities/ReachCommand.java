package com.expecticament.helpfulcommands.command.abilities;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.config.SettingManager;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class ReachCommand extends BaseCommand {
    private static final PermissionRequirement REACH =
            new PermissionRequirement("command.reach", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement REACH_OTHERS =
            new PermissionRequirement("command.reach.others", PermissionLevel.GAMEMASTERS);

    public ReachCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, REACH);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.argument("range", DoubleArgument.doubleArg(0))
                        .executes(ctx -> execute(
                                ctx,
                                DoubleArgument.getDouble(ctx, "range"),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(REACH_OTHERS.asPredicate())
                                .executes(ctx -> execute(
                                        ctx,
                                        DoubleArgument.getDouble(ctx, "range"),
                                        EntityArgument.getPlayers(ctx, "targets")
                                ))
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            double range,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        double limit = sourcePlayer == null
                ? settingManager.getValueOrDefault(HcSetting.REACH_RANGE_LIMIT)
                : settingManager.getValueOrDefault(HcSetting.REACH_RANGE_LIMIT, sourcePlayer.getUUID());
        if (range > limit) {
            throw CommandExceptions.RANGE_EXCEEDED.create(source, Component
                    .literal(Double.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        Component reachComponent = Component
                .literal(String.valueOf(range))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                getBaseTranslationKey() + (range <= 0 ? ".reset" : ""),
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            if (setReach(target, range)) {
                feedback.track(target, reachComponent);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.player(source, target), reachComponent)
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), reachComponent);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static boolean setReach(@NotNull ServerPlayer player, double range) {
        AttributeInstance blockRange = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        AttributeInstance entityRange = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (blockRange == null || entityRange == null) {
            return false;
        }

        boolean reset = range <= 0;
        double newBlockRange = reset ? Attributes.BLOCK_INTERACTION_RANGE.value().getDefaultValue() : range;
        double newEntityRange = reset ? Attributes.ENTITY_INTERACTION_RANGE.value().getDefaultValue() : range;
        if (blockRange.getBaseValue() == newBlockRange && entityRange.getBaseValue() == newEntityRange) {
            return false;
        }
        blockRange.setBaseValue(newBlockRange);
        entityRange.setBaseValue(newEntityRange);

        return true;
    }
}

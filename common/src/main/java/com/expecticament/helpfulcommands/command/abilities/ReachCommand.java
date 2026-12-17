package com.expecticament.helpfulcommands.command.abilities;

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
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class ReachCommand extends BaseCommand {
    private static final PermissionCheck REACH = HcPermissions.require(
            "command.reach",
            PermissionLevel.GAMEMASTERS
    );

    private static final PermissionCheck REACH_OTHERS = HcPermissions.require(
            "command.reach.others",
            PermissionLevel.GAMEMASTERS
    );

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
                .then(Commands.argument("range", FloatArgument.floatArg(0))
                        .executes(ctx -> executeSelf(
                                ctx,
                                FloatArgument.getFloat(ctx, "range"))
                        )
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(REACH_OTHERS))
                                .executes(ctx -> executeOthers(
                                        ctx,
                                        FloatArgument.getFloat(ctx, "range"),
                                        EntityArgument.getPlayers(ctx, "targets"))
                                )
                        )
                );
    }

    private static int executeSelf(
            @NotNull CommandContext<CommandSourceStack> ctx,
            float reach
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        if (!setReach(player, reach)) {
            return 0;
        }

        source.sendSuccess(() -> Feedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.reach." + (reach <= 0 ? "reset." : "") + "self",
                Component.literal(String.valueOf(reach)).setStyle(Components.colorStyle(StyleColor.PRIMARY))
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            float reach,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, reach);
        }

        Component reachComponent = Component
                .literal(String.valueOf(reach))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));
        String keyPrefix = Constants.MOD_ID + ".commands.reach." + (reach <= 0 ? "reset." : "");
        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        List<ServerPlayer> affected = targets.stream()
                .filter(player -> setReach(player, reach))
                .peek(player -> {
                    if (commandFeedback && player != sourcePlayer) {
                        player.sendSystemMessage(new ComponentBuilder(player)
                                .appendTranslatable(
                                        keyPrefix + "affected",
                                        Components.colorStyle(StyleColor.AFFECTED_NEUTRAL),
                                        reachComponent
                                )
                                .build());
                    }
                })
                .toList();

        if (affected.isEmpty()) {
            throw EntityArgument.NO_PLAYERS_FOUND.create();
        }

        Component message = affected.size() == 1
                ? Feedback.successMessage(
                        source,
                        keyPrefix + "other",
                        reachComponent,
                        Components.player(source, affected.getFirst())
                )
                : Feedback.successMessage(
                        source,
                        keyPrefix + "others",
                        reachComponent,
                        Components.affectedEntitiesNumber(affected)
        );

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static boolean setReach(@NotNull ServerPlayer player, float reach) {
        AttributeInstance blockRange = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        AttributeInstance entityRange = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (blockRange == null || entityRange == null) {
            return false;
        }

        boolean reset = reach <= 0;
        double newBlockRange = reset ? Attributes.BLOCK_INTERACTION_RANGE.value().getDefaultValue() : reach;
        double newEntityRange = reset ? Attributes.ENTITY_INTERACTION_RANGE.value().getDefaultValue() : reach;
        if (blockRange.getBaseValue() == newBlockRange && entityRange.getBaseValue() == newEntityRange) {
            return false;
        }
        
        blockRange.setBaseValue(newBlockRange);
        entityRange.setBaseValue(newEntityRange);

        return true;
    }
}

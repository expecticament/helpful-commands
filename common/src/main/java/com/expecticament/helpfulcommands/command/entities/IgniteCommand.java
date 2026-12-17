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
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class IgniteCommand extends BaseCommand {
    private static final PermissionCheck IGNITE = HcPermissions.require("command.ignite", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck IGNITE_OTHERS = HcPermissions.require("command.ignite.others", PermissionLevel.GAMEMASTERS);

    public IgniteCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, IGNITE);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .then(Commands.argument("duration_seconds", FloatArgument.floatArg(1f))
                        .executes(ctx -> executeSelf(ctx, FloatArgument.getFloat(ctx, "duration_seconds")))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(IGNITE_OTHERS))
                                .executes(ctx -> executeOthers(ctx, FloatArgument.getFloat(ctx, "duration_seconds"), EntityArgument.getEntities(ctx, "targets")))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx, float duration) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        if (!ignite(player, duration)) {
            return 0;
        }

        Component durationComponent = new ComponentBuilder(source)
                .appendTranslatable(Constants.MOD_ID + ".commands.ignite.duration", Components.colorStyle(StyleColor.PRIMARY), Component.literal(String.valueOf(duration)))
                .build();

        source.sendSuccess(() -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.ignite.self", durationComponent), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, float duration, @NotNull Collection<? extends Entity> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, duration);
        }

        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        List<? extends Entity> affected = targets.stream()
                .filter(entity -> ignite(entity, duration))
                .peek(entity -> {
                    if (commandFeedback && entity instanceof ServerPlayer target && target != sourcePlayer) {
                        target.sendSystemMessage(new ComponentBuilder(target)
                                .appendTranslatable(Constants.MOD_ID + ".commands.ignite.affected", Components.colorStyle(StyleColor.AFFECTED_NEGATIVE))
                                .build());
                    }
                })
                .toList();

        if (affected.isEmpty()) {
            throw EntityArgument.NO_ENTITIES_FOUND.create();
        }

        Component durationComponent = new ComponentBuilder(source)
                .appendTranslatable(Constants.MOD_ID + ".commands.ignite.duration", Components.colorStyle(StyleColor.PRIMARY), Component.literal(String.valueOf(duration)).setStyle(Components.colorStyle(StyleColor.PRIMARY)))
                .build();
        Component message = affected.size() == 1
                ? Feedback.successMessage(source, Constants.MOD_ID + ".commands.ignite.other", Components.entity(source, affected.getFirst()), durationComponent)
                : Feedback.successMessage(source, Constants.MOD_ID + ".commands.ignite.others", Components.affectedEntitiesNumber(affected), durationComponent);

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static boolean ignite(@NotNull Entity entity, float duration) {
        if (!(entity.isAlive() && !entity.fireImmune())) {
            return false;
        }

        if (entity instanceof ServerPlayer player && player.getAbilities().invulnerable) {
            return false;
        }

        entity.igniteForSeconds(duration);

        return true;
    }
}

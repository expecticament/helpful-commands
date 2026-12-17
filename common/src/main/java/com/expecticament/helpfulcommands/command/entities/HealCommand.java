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
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class HealCommand extends BaseCommand {
    private static final PermissionCheck HEAL = HcPermissions.require("command.heal", PermissionLevel.GAMEMASTERS);

    private static final PermissionCheck HEAL_OTHERS = HcPermissions.require("command.heal.others", PermissionLevel.GAMEMASTERS);

    public HealCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, HEAL);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .executes(ctx -> executeSelf(ctx, 0))
                .then(Commands.argument("hearts", FloatArgument.floatArg(0))
                        .requires(Commands.hasPermission(HEAL_OTHERS))
                        .executes(ctx -> executeSelf(ctx, FloatArgument.getFloat(ctx, "hearts")))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .executes(ctx -> executeOthers(ctx, FloatArgument.getFloat(ctx, "hearts"), EntityArgument.getEntities(ctx, "targets")))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx, float hearts) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        if (!heal(player, hearts)) {
            return 0;
        }

        source.sendSuccess(() -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.heal.self"), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, float hearts, @NotNull Collection<? extends Entity> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, hearts);
        }

        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        List<? extends Entity> affected = targets.stream()
                .filter(entity -> heal(entity, hearts))
                .peek(entity -> {
                    if (commandFeedback && entity instanceof ServerPlayer target && target != sourcePlayer) {
                        target.sendSystemMessage(new ComponentBuilder(target)
                                .appendTranslatable(Constants.MOD_ID + ".commands.heal.affected", Components.colorStyle(StyleColor.AFFECTED_POSITIVE))
                                .build());
                    }
                })
                .toList();

        if (affected.isEmpty()) {
            throw EntityArgument.NO_ENTITIES_FOUND.create();
        }

        Component message = affected.size() == 1
                ? Feedback.successMessage(source, Constants.MOD_ID + ".commands.heal.other", Components.entity(source, affected.getFirst()))
                : Feedback.successMessage(source, Constants.MOD_ID + ".commands.heal.others", Components.affectedEntitiesNumber(affected));

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static boolean heal(@NotNull Entity entity, float hearts) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.getHealth() >= living.getMaxHealth()) {
            return false;
        }

        if (hearts <= 0) {
            living.setHealth(living.getMaxHealth());
        } else {
            living.heal(hearts * 2);
        }

        return true;
    }
}

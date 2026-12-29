package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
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
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class MoreCommand extends BaseCommand {
    private static final PermissionRequirement MORE =
            new PermissionRequirement("command.more", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement MORE_OTHERS =
            new PermissionRequirement("command.more.others", PermissionLevel.GAMEMASTERS);

    private static final Dynamic2CommandExceptionType AMOUNT_EXCEEDED =
            CommandExceptions.withComponent(Constants.MOD_ID + ".commands.more.error.amount_exceeded");

    public MoreCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, MORE);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(ctx, 0, List.of(requirePlayer(ctx.getSource()))))
                .then(Commands.argument("amount", IntegerArgument.integer(1))
                        .executes(ctx -> execute(
                                ctx,
                                IntegerArgument.getInteger(ctx, "amount"),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(MORE_OTHERS.asPredicate())
                                .executes(ctx -> execute(
                                        ctx,
                                        IntegerArgument.getInteger(ctx, "amount"),
                                        EntityArgument.getPlayers(ctx, "targets")
                                ))
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int amount,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();
        boolean selfOnly = targets.size() == 1 && targets.iterator().next() == sourcePlayer;

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        int limit = sourcePlayer == null
                ? settingManager.getValueOrDefault(HcSetting.MORE_AMOUNT_LIMIT)
                : settingManager.getValueOrDefault(HcSetting.MORE_AMOUNT_LIMIT, sourcePlayer.getUUID());
        if (amount > limit) {
            throw AMOUNT_EXCEEDED.create(source, Component
                    .literal(Integer.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        if (amount == 0) {
            ItemStack stack = requirePlayer(source).getMainHandItem();
            if (stack.isEmpty()) {
                throw CommandExceptions.EMPTY_MAIN_HAND.create(source);
            }
            amount = Math.min(stack.getMaxStackSize() - stack.getCount(), limit);
            if (amount <= 0) {
                return 0;
            }
        }

        Component amountComponent = Component
                .literal(Integer.toString(amount))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                getBaseTranslationKey(),
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            ItemStack itemStack = target.getMainHandItem();
            if (itemStack.isEmpty()) {
                if (selfOnly) {
                    throw CommandExceptions.EMPTY_MAIN_HAND.create(source);
                }
                continue;
            }

            giveItems(target, itemStack, amount);
            feedback.track(target, amountComponent, Components.item(itemStack));
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(
                        Components.player(source, target),
                        amountComponent,
                        Components.item(target.getMainHandItem())
                )
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), amountComponent);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static void giveItems(@NotNull ServerPlayer player, @NotNull ItemStack itemStack, int amount) {
        int remaining = amount;
        int maxStackSize = itemStack.getMaxStackSize();

        while (remaining > 0) {
            int size = Math.min(maxStackSize, remaining);
            remaining -= size;
            ItemStack copyToDrop = itemStack.copyWithCount(size);
            boolean added = player.getInventory().add(copyToDrop);
            if (added && copyToDrop.isEmpty()) {
                ItemEntity drop = player.createItemStackToDrop(itemStack.copy(), false, false);
                if (drop != null) {
                    drop.makeFakeItem();
                    drop.level().addFreshEntity(drop);
                }

                player.level().playSound(
                        (Entity)null,
                        player.getX(),
                        player.getY(),
                        player.getZ(),
                        SoundEvents.ITEM_PICKUP,
                        SoundSource.PLAYERS,
                        0.2F,
                        ((player.getRandom().nextFloat() - player.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F
                );
                player.containerMenu.broadcastChanges();
            } else {
                ItemEntity drop = player.createItemStackToDrop(copyToDrop, false, false);
                if (drop != null) {
                    drop.setNoPickUpDelay();
                    drop.setTarget(player.getUUID());
                    drop.level().addFreshEntity(drop);
                }
            }
        }
    }
}

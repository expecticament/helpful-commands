package com.expecticament.helpfulcommands.command.inventory;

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
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public final class MoreCommand extends BaseCommand {
    private static final PermissionCheck MORE = HcPermissions.require(
            "command.more",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck MORE_OTHERS = HcPermissions.require(
            "command.more.others",
            PermissionLevel.GAMEMASTERS
    );

    private static final DynamicCommandExceptionType STACK_FULL = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.more.error.stack_full"
            )
    );
    private static final Dynamic2CommandExceptionType AMOUNT_EXCEEDED = new Dynamic2CommandExceptionType(
            (source, maxAmount) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.more.error.amount_exceeded",
                    Component.literal(maxAmount.toString()).setStyle(Components.colorStyle(StyleColor.PRIMARY))
            )
    );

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
                .executes(ctx -> executeSelf(ctx, 0))
                .then(Commands.argument("amount", IntegerArgument.integer(1))
                        .executes(ctx ->
                                executeSelf(ctx, IntegerArgument.getInteger(ctx, "amount"))
                        )
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(MORE_OTHERS))
                                .executes(ctx ->
                                        executeOthers(
                                                ctx,
                                                IntegerArgument.getInteger(ctx, "amount"),
                                                EntityArgument.getPlayers(ctx, "targets")
                                        )
                                )
                        )
                );
    }

    private static int executeSelf(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int amount
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        ItemStack itemStack = player.getMainHandItem();
        if (itemStack.isEmpty()) {
            throw EMPTY_MAIN_HAND.create(source);
        }

        int maxAmount = 63; // TODO: config
        int count = amount == 0
                ? Math.min(itemStack.getMaxStackSize() - itemStack.getCount(), maxAmount)
                : amount;

        if (count <= 0) {
            throw STACK_FULL.create(source);
        }

        if (count > maxAmount) {
            throw AMOUNT_EXCEEDED.create(source, maxAmount);
        }

        giveItems(player, itemStack, count);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.more.self",
                Component.literal(Integer.toString(count)).setStyle(Components.colorStyle(StyleColor.PRIMARY)),
                Components.item(itemStack)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int amount,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, amount);
        }

        int maxAmount = 63; // TODO: config
        if (amount > maxAmount) {
            throw AMOUNT_EXCEEDED.create(source, maxAmount);
        }

        Component amountComponent = Component
                .literal(Integer.toString(amount))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.more",
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            ItemStack itemStack = target.getMainHandItem();
            if (itemStack.isEmpty()) {
                continue;
            }

            giveItems(target, itemStack, amount);
            feedback.track(target, amountComponent, Components.item(itemStack));
        }

        if (feedback.isEmpty()) {
            throw NO_ITEMS_FOUND.create(source);
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(
                        amountComponent,
                        Components.item(target.getMainHandItem()),
                        Components.player(source, target)
                )
                : feedback.multipleSuccessMessage(amountComponent, feedback.countComponent(CommandFeedback.ENTITIES));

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

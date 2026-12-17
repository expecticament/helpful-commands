package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Feedback;
import com.expecticament.helpfulcommands.util.GameRulesUtil;
import com.expecticament.helpfulcommands.util.SoundUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class HatCommand extends BaseCommand {
    private static final PermissionCheck HAT = HcPermissions.require("command.hat", PermissionLevel.ALL);
    private static final PermissionCheck HAT_ITEM = HcPermissions.require("command.hat.item", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck HAT_ITEM_OTHERS = HcPermissions.require("command.hat.item.others", PermissionLevel.GAMEMASTERS);

    public HatCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, HAT);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .executes(HatCommand::executeSelf)
                .then(Commands.argument("item", ItemArgument.item())
                        .requires(Commands.hasPermission(HAT_ITEM))
                        .executes(ctx -> executeSelf(ctx, ItemArgument.getItem(ctx, "item").createItemStack(1), false))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(HAT_ITEM_OTHERS))
                                .executes(ctx -> executeOthers(ctx, ItemArgument.getItem(ctx, "item").createItemStack(1), EntityArgument.getPlayers(ctx, "targets")))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = requirePlayer(ctx.getSource());
        return executeSelf(ctx, player.getMainHandItem().copy(), true);
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull ItemStack itemStack, boolean fromMainHand) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        if (fromMainHand) {
            Inventory inventory = player.getInventory();
            inventory.setItem(inventory.getSelectedSlot(), player.getItemBySlot(EquipmentSlot.HEAD));
        }

        if (!equipHat(player, itemStack)) {
            return 0;
        }

        Component message = Feedback.successMessage(source, "%s.commands.hat.%sself".formatted(Constants.MOD_ID, itemStack.isEmpty() ? "remove." : ""), Components.item(itemStack));
        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull ItemStack itemStack, @NotNull Collection<ServerPlayer> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, itemStack, false);
        }

        boolean remove = itemStack.isEmpty();
        Component itemName = Components.item(itemStack);

        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        List<ServerPlayer> affected = new ArrayList<>();
        for (ServerPlayer target : targets) {
            if (!equipHat(target, itemStack)) {
                continue;
            }

            if (commandFeedback && target != sourcePlayer) {
                Component affectedMessage = new ComponentBuilder(target)
                        .appendTranslatable("%s.commands.hat.%saffected".formatted(Constants.MOD_ID, remove ? "remove." : ""), Components.colorStyle(StyleColor.AFFECTED_NEUTRAL), itemName)
                        .build();
                target.sendSystemMessage(affectedMessage);
            }

            affected.add(target);
        }

        if (affected.isEmpty()) {
            throw EntityArgument.NO_PLAYERS_FOUND.create();
        }

        Component message;
        if (affected.size() == 1) {
            Component targetName = Components.player(source, affected.getFirst());
            message = remove
                    ? Feedback.successMessage(source, Constants.MOD_ID + ".commands.hat.remove.other", targetName)
                    : Feedback.successMessage(source, Constants.MOD_ID + ".commands.hat.other", itemName, targetName);
        } else {
            Component count = Components.affectedEntitiesNumber(affected);
            message = remove
                    ? Feedback.successMessage(source, Constants.MOD_ID + ".commands.hat.remove.others", count)
                    : Feedback.successMessage(source, Constants.MOD_ID + ".commands.hat.others", itemName, count);
        }

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static boolean equipHat(@NotNull ServerPlayer player, @NotNull ItemStack hat) {
        ItemStack current = player.getItemBySlot(EquipmentSlot.HEAD);
        if (hat.isEmpty() && current.isEmpty()) {
            return false;
        }

        player.setItemSlot(EquipmentSlot.HEAD, hat.copy());
        SoundUtil.playSound(player, SoundEvents.ARMOR_EQUIP_GENERIC.value(), 0.5f, 1f);

        return true;
    }
}

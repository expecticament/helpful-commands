package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.util.SoundUtil;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class HatCommand extends BaseCommand {
    private static final PermissionCheck HAT = HcPermissions.require(
            "command.hat",
            PermissionLevel.ALL
    );
    private static final PermissionCheck HAT_ITEM = HcPermissions.require(
            "command.hat.item",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck HAT_ITEM_OTHERS = HcPermissions.require(
            "command.hat.item.others",
            PermissionLevel.GAMEMASTERS
    );

    public HatCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, HAT);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> {
                    ServerPlayer player = requirePlayer(ctx.getSource());
                    ItemStack hat = player.getMainHandItem().copy();
                    player.setItemInHand(InteractionHand.MAIN_HAND, player.getItemBySlot(EquipmentSlot.HEAD));
                    return execute(ctx, hat, List.of(player));
                })
                .then(Commands.argument("item", ItemArgument.item())
                        .requires(Commands.hasPermission(HAT_ITEM))
                        .executes(ctx -> execute(
                                ctx,
                                ItemArgument.getItem(ctx, "item").createItemStack(1),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(HAT_ITEM_OTHERS))
                                .executes(ctx -> execute(
                                        ctx,
                                        ItemArgument.getItem(ctx, "item").createItemStack(1),
                                        EntityArgument.getPlayers(ctx, "targets")
                                ))
                        )
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull ItemStack itemStack,
            @NotNull Collection<ServerPlayer> targets
    ) {
        CommandSourceStack source = ctx.getSource();

        boolean remove = itemStack.isEmpty();
        Component itemName = Components.item(itemStack);

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.hat" + (remove ? ".remove" : ""),
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            if (equipHat(target, itemStack)) {
                feedback.track(target, itemName);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.player(source, target), itemName)
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), itemName);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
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

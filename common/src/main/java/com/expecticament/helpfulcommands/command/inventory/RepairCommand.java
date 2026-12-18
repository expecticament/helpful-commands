package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class RepairCommand extends BaseCommand {
    private static final PermissionCheck REPAIR = HcPermissions.require(
            "command.repair",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck REPAIR_OTHERS = HcPermissions.require(
            "command.repair.others",
            PermissionLevel.GAMEMASTERS
    );

    private static final DynamicCommandExceptionType ITEM_NOT_DAMAGEABLE = new DynamicCommandExceptionType(
            source -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.repair.error.item_not_damageable"
            )
    );

    public RepairCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, REPAIR);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(
                        ctx,
                        List.of(requirePlayer(ctx.getSource()))
                ))
                .then(Commands.argument("targets", EntityArgument.players())
                        .requires(Commands.hasPermission(REPAIR_OTHERS))
                        .executes(ctx -> execute(
                                ctx,
                                EntityArgument.getPlayers(ctx, "targets")
                        ))
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        boolean selfOnly = targets.size() == 1 && targets.iterator().next() == source.getPlayer();

        CommandFeedback<AffectedItem, Component> feedback = AffectedItem.feedback(
                source,
                Constants.MOD_ID + ".commands.repair",
                StyleColor.AFFECTED_POSITIVE
        );

        for (ServerPlayer target : targets) {
            ItemStack itemStack = target.getMainHandItem();
            if (itemStack.isEmpty()) {
                if (selfOnly) {
                    throw EMPTY_MAIN_HAND.create(source);
                }
                continue;
            }

            if (!itemStack.isDamageableItem()) {
                if (selfOnly) {
                    throw ITEM_NOT_DAMAGEABLE.create(source);
                }
                continue;
            }
            if (!itemStack.isDamaged()) {
                continue;
            }

            itemStack.setDamageValue(0);
            Component itemName = Components.item(itemStack);
            feedback.track(new AffectedItem(target, itemName), itemName);
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        AffectedItem entry = feedback.getOnlyEntry();
        Component message = entry != null
                ? feedback.singleSuccessMessage(Components.player(source, entry.player()), entry.originalItem())
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.PLAIN));

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }
}

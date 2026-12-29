package com.expecticament.helpfulcommands.command.world;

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
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.item.ItemPredicateArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

public final class KillitemsCommand extends BaseCommand {
    private static final PermissionRequirement KILLITEMS =
            new PermissionRequirement("command.killitems", PermissionLevel.GAMEMASTERS);

    public KillitemsCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, KILLITEMS);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(ctx, 0, null))
                .then(Commands.argument("range_cubic", IntegerArgument.integer(1))
                        .executes(ctx -> execute(
                                ctx,
                                IntegerArgument.getInteger(ctx, "range_cubic"),
                                null
                        ))
                        .then(Commands.argument("filter", ItemPredicateArgument.itemPredicate())
                                .executes(ctx -> execute(
                                        ctx,
                                        IntegerArgument.getInteger(ctx, "range_cubic"),
                                        ItemPredicateArgument.getItemPredicate(ctx, "filter")
                                ))
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int range,
            @Nullable Predicate<ItemStack> itemPredicate
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        int limit = sourcePlayer == null
                ? settingManager.getValueOrDefault(HcSetting.KILLITEMS_RANGE_LIMIT)
                : settingManager.getValueOrDefault(HcSetting.KILLITEMS_RANGE_LIMIT, sourcePlayer.getUUID());
        if (range == 0) {
            range = Math.min(limit, HcSetting.KILLITEMS_RANGE_LIMIT.getDefaultValue());
        } else if (range > limit) {
            throw CommandExceptions.RANGE_EXCEEDED.create(source, Component
                    .literal(Integer.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        Vec3 center = source.getPosition();
        ServerLevel level = source.getLevel();
        AABB aabb = new AABB(
                center.x - range,
                center.y - range,
                center.z - range,
                center.x + range,
                center.y + range,
                center.z + range
        );

        List<ItemEntity> itemEntities = level.getEntitiesOfClass(
                ItemEntity.class,
                aabb,
                itemEntity -> itemPredicate == null || itemPredicate.test(itemEntity.getItem())
        );

        CommandFeedback<ItemEntity, Component> feedback = CommandFeedback.items(source, getBaseTranslationKey());

        for (ItemEntity itemEntity : itemEntities) {
            if (itemEntity.getItem().isEmpty()) {
                continue;
            }

            feedback.trackSilently(itemEntity);
            itemEntity.discard();
        }

        if (feedback.isEmpty()) {
            throw CommandExceptions.NO_ITEMS_FOUND.create(source);
        }

        source.sendSuccess(() -> feedback.countSuccessMessage(
                feedback.countComponent(CommandFeedback.COUNTED)
        ), true);

        return feedback.getTotal();
    }
}

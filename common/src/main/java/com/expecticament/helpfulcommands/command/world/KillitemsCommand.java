package com.expecticament.helpfulcommands.command.world;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Feedback;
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
import net.minecraft.server.permissions.PermissionCheck;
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
    private static final PermissionCheck KILLITEMS = HcPermissions.require(
            "command.killitems",
            PermissionLevel.GAMEMASTERS
    );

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
                                null)
                        )
                        .then(Commands.argument("filter", ItemPredicateArgument.itemPredicate())
                                .executes(ctx -> execute(
                                        ctx,
                                        IntegerArgument.getInteger(ctx, "range_cubic"),
                                        ItemPredicateArgument.getItemPredicate(ctx, "filter"))
                                )
                        )
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int range,
            @Nullable Predicate<ItemStack> itemPredicate
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        int maxRange = /*PermissionsUtil.getMetaOrElseConfigValue(src, ConfigManager.CONFIG_FIELD.KILLITEMS_MAX_RANGE)*/ 256; // TODO: config / permission meta
        if (range < 1) {
            range = maxRange;
        } else if (range > maxRange){
            throw RANGE_EXCEEDED.create(source, maxRange);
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
        boolean multiple = false;
        for (ItemEntity itemEntity : itemEntities) {
            if (!multiple && itemEntity.getItem().getCount() > 1) {
                multiple = true;
            }

            itemEntity.discard();
        }

        if (itemEntities.isEmpty()) {
            throw NO_ITEMS_FOUND.create(source);
        }

        Component message = Feedback.successMessageSingularOrPlural(
                source,
                Constants.MOD_ID + ".commands.killitems",
                itemEntities.size() == 1 && !multiple,
                Components.affectedEntitiesNumber(itemEntities)
        );

        source.sendSuccess(() -> message, true);

        return itemEntities.size();
    }
}

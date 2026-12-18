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
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

public final class RenameCommand extends BaseCommand {
    private static final PermissionCheck RENAME = HcPermissions.require(
            "command.rename",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck RENAME_OTHERS = HcPermissions.require(
            "command.rename.others",
            PermissionLevel.GAMEMASTERS
    );

    private enum RenameResult {
        RENAMED,
        REMOVED,
        SAME_NAME,
        NO_CUSTOM_NAME
    }

    private static final DynamicCommandExceptionType SAME_NAME = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.rename.error.same_name"
            )
    );
    private static final DynamicCommandExceptionType NO_CUSTOM_NAME = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.rename.error.no_custom_name"
            )
    );

    public RenameCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, RENAME);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.argument("new_name", StringArgument.string())
                        .suggests(SuggestLiteralString.suggestLiteral("\"\""))
                        .executes(ctx -> executeSelf(
                                ctx,
                                StringArgument.getString(ctx, "new_name"))
                        )
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(RENAME_OTHERS))
                                .executes(ctx -> executeOthers(
                                        ctx,
                                        StringArgument.getString(ctx, "new_name"),
                                        EntityArgument.getPlayers(ctx, "targets"))
                                )
                        )
                );
    }

    private static int executeSelf(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String newName
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        ItemStack itemStack = player.getMainHandItem();
        if (itemStack.isEmpty()) {
            throw EMPTY_MAIN_HAND.create(source);
        }

        Component oldName = Components.item(itemStack);
        RenameResult result = rename(itemStack, newName);
        Component message = switch (result) {
            case SAME_NAME -> throw SAME_NAME.create(source);
            case NO_CUSTOM_NAME -> throw NO_CUSTOM_NAME.create(source);
            case RENAMED -> CommandFeedback.successMessage(
                    source,
                    Constants.MOD_ID + ".commands.rename.self",
                    oldName,
                    nameComponent(newName)
            );
            case REMOVED -> CommandFeedback.successMessage(
                    source,
                    Constants.MOD_ID + ".commands.rename.remove.self",
                    oldName
            );
        };

        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String newName,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, newName);
        }

        boolean remove = newName.isEmpty();
        Component newNameComponent = nameComponent(newName);
        CommandFeedback<AffectedItem, Component> feedback = AffectedItem.feedback(
                source,
                Constants.MOD_ID + ".commands.rename" + (remove ? ".remove" : ""),
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            ItemStack itemStack = target.getMainHandItem();
            if (itemStack.isEmpty()) {
                continue;
            }

            Component oldName = Components.item(itemStack);
            RenameResult result = rename(itemStack, newName);
            if (result == RenameResult.SAME_NAME || result == RenameResult.NO_CUSTOM_NAME) {
                continue;
            }

            feedback.track(new AffectedItem(target, oldName), oldName, newNameComponent);
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        AffectedItem entry = feedback.getOnlyEntry();
        Component message = entry != null
                ? feedback.singleSuccessMessage(
                        Components.player(source, entry.player()),
                        entry.originalItem(),
                        newNameComponent
                )
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.PLAIN), newNameComponent);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static @NotNull RenameResult rename(@NotNull ItemStack itemStack, @NotNull String newName) {
        if (newName.isEmpty()) {
            if (itemStack.get(DataComponents.CUSTOM_NAME) == null) {
                return RenameResult.NO_CUSTOM_NAME;
            }
            itemStack.remove(DataComponents.CUSTOM_NAME);

            return RenameResult.REMOVED;
        }

        if (itemStack.getHoverName().getString().equals(newName)) {
            return RenameResult.SAME_NAME;
        }

        itemStack.set(DataComponents.CUSTOM_NAME, Component.literal(newName));

        return RenameResult.RENAMED;
    }

    private static @NotNull Component nameComponent(@NotNull String name) {
        return Component.literal(name).setStyle(Components.colorStyle(StyleColor.PRIMARY));
    }
}

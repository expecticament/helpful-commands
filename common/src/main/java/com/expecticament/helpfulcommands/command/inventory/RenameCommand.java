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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RenameCommand extends BaseCommand {
    private static final PermissionCheck RENAME = HcPermissions.require("command.rename", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck RENAME_OTHERS = HcPermissions.require("command.rename.others", PermissionLevel.GAMEMASTERS);

    private enum RenameResult {
        RENAMED,
        REMOVED,
        SAME_NAME,
        NO_CUSTOM_NAME
    }

    private static final DynamicCommandExceptionType SAME_NAME = new DynamicCommandExceptionType(source ->
            Feedback.errorMessage((CommandSourceStack) source, Constants.MOD_ID + ".commands.rename.error.same_name")
    );
    private static final DynamicCommandExceptionType NO_CUSTOM_NAME = new DynamicCommandExceptionType(source ->
            Feedback.errorMessage((CommandSourceStack) source, Constants.MOD_ID + ".commands.rename.error.no_custom_name")
    );

    public RenameCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, RENAME);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .then(Commands.argument("new_name", StringArgument.string())
                        .suggests(SuggestLiteralString.suggestLiteral("\"\""))
                        .executes(ctx -> executeSelf(ctx, StringArgument.getString(ctx, "new_name")))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(Commands.hasPermission(RENAME_OTHERS))
                                .executes(ctx -> executeOthers(ctx, StringArgument.getString(ctx, "new_name"), EntityArgument.getPlayers(ctx, "targets")))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String newName) throws CommandSyntaxException {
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
            case RENAMED -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.rename.self", oldName, nameComponent(newName));
            case REMOVED -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.rename.remove.self", oldName);
        };

        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String newName, @NotNull Collection<ServerPlayer> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, newName);
        }

        boolean remove = newName.isEmpty();
        Component newNameComponent = nameComponent(newName);
        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());

        Map<ServerPlayer, Component> affected = new LinkedHashMap<>();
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

            if (commandFeedback && target != sourcePlayer) {
                Component affectedMessage;
                if (result == RenameResult.REMOVED) {
                    affectedMessage = new ComponentBuilder(target)
                            .appendTranslatable(Constants.MOD_ID + ".commands.rename.remove.affected", Components.colorStyle(StyleColor.AFFECTED_NEUTRAL), oldName)
                            .build();
                } else {
                    affectedMessage = new ComponentBuilder(target)
                            .appendTranslatable(Constants.MOD_ID + ".commands.rename.affected", Components.colorStyle(StyleColor.AFFECTED_NEUTRAL), oldName, newNameComponent)
                            .build();
                }

                target.sendSystemMessage(affectedMessage);
            }

            affected.put(target, oldName);
        }

        if (affected.isEmpty()) {
            throw NO_ITEMS_FOUND.create(source);
        }

        Component message;
        if (affected.size() == 1) {
            Map.Entry<ServerPlayer, Component> entry = affected.entrySet().iterator().next();
            Component targetName = Components.player(source, entry.getKey());
            Component oldName = entry.getValue();
            message = Feedback.successMessage(source, "%s.commands.rename.%sother".formatted(Constants.MOD_ID, remove ? "remove." : ""), targetName, oldName, newNameComponent);
        } else {
            Component count = Components.affectedEntitiesNumber(List.copyOf(affected.keySet()));
            message = Feedback.successMessage(source, "%s.commands.rename.%sothers".formatted(Constants.MOD_ID, remove ? "remove." : ""), count, newNameComponent);
        }

        source.sendSuccess(() -> message, true);

        return affected.size();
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

package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.inventory.EchestMenu;
import com.expecticament.helpfulcommands.inventory.OfflinePlayerInventory;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.UUID;

public final class EchestCommand extends BaseCommand {
    private static final PermissionCheck ECHEST = HcPermissions.require(
            "command.echest",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck ECHEST_OTHER = HcPermissions.require(
            "command.echest.other",
            PermissionLevel.GAMEMASTERS
    );

    public EchestCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, ECHEST);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(EchestCommand::executeSelf)
                .then(Commands.argument("target", GameProfileArgument.gameProfile())
                        .requires(Commands.hasPermission(ECHEST_OTHER))
                        .executes(ctx -> execute(
                                ctx,
                                GameProfileArgument.getGameProfiles(ctx, "target")
                        ))
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer viewer = requirePlayer(source);
        openMenu(viewer, viewer, viewer.getEnderChestInventory(), Component.translatable("container.enderchest"));

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.echest.self"
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Collection<NameAndId> gameProfiles
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer viewer = requirePlayer(source);
        MinecraftServer server = source.getServer();

        NameAndId profile = gameProfiles.iterator().next();
        String name = profile.name();
        UUID uuid = server.usesAuthentication() ? profile.id() : UUIDUtil.createOfflinePlayerUUID(name);
        ServerPlayer target = server.getPlayerList().getPlayer(uuid);
        if (target == viewer) {
            return executeSelf(ctx);
        }

        ComponentBuilder title = new ComponentBuilder(viewer)
                .setStyle(Style.EMPTY)
                .appendTranslatable(Constants.MOD_ID + ".commands.echest.screen_title", Component.literal(name));

        SimpleContainer inventory;
        if (target != null) {
            inventory = target.getEnderChestInventory();
        } else {
            inventory = OfflinePlayerInventory
                    .open(server, uuid, OfflinePlayerInventory.Type.ENDER_CHEST)
                    .orElseThrow(() -> PLAYER_DATA_UNAVAILABLE.create(source, Components.player(source, name)));
            title
                    .appendLiteral(" (")
                    .appendTranslatable(Constants.MOD_ID + ".common.offline")
                    .appendLiteral(")");
        }

        openMenu(viewer, target, inventory, title.build());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.echest.other",
                target != null
                        ? Components.player(source, target)
                        : Components.player(source, name)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static void openMenu(
            @NotNull ServerPlayer viewer,
            @Nullable ServerPlayer target,
            @NotNull SimpleContainer inventory,
            @NotNull Component title
    ) {
        viewer.openMenu(new SimpleMenuProvider((id, viewerInventory, player) ->
                new EchestMenu(
                        id,
                        viewerInventory,
                        target,
                        inventory
                ), title)
        );
    }
}

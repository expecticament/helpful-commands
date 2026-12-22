package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.inventory.InvseeMenu;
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
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.UUID;

public final class InvseeCommand extends BaseCommand {
    private static final PermissionCheck INVSEE =
            HcPermissions.require("command.invsee", PermissionLevel.GAMEMASTERS);

    public InvseeCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, INVSEE);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.argument("target", GameProfileArgument.gameProfile())
                        .executes(ctx -> execute(
                                ctx,
                                GameProfileArgument.getGameProfiles(ctx, "target")
                        ))
                );
    }

    private int execute(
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
            throw CommandExceptions.TARGET_MUST_BE_OTHER_PLAYER.create(source);
        }

        ComponentBuilder title = new ComponentBuilder(viewer)
                .setStyle(Style.EMPTY)
                .appendTranslatable(getBaseTranslationKey() + ".screen_title", Component.literal(name));

        Container inventory;
        if (target != null) {
            inventory = target.getInventory();
        } else {
            inventory = OfflinePlayerInventory
                    .open(server, uuid, OfflinePlayerInventory.Type.INVENTORY)
                    .orElseThrow(() -> CommandExceptions.PLAYER_DATA_UNAVAILABLE.create(
                            source,
                            Components.player(source, name)
                    ));
            title
                    .appendLiteral(" (")
                    .appendTranslatable(Constants.MOD_ID + ".common.offline")
                    .appendLiteral(")");
        }

        viewer.openMenu(new SimpleMenuProvider(
                (id, viewerInventory, player) -> new InvseeMenu(id, viewerInventory, inventory),
                title.build()
        ));
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey(),
                Components.player(source, target, name)
        ), true);

        return Command.SINGLE_SUCCESS;
    }
}

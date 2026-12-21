package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.util.LevelUtil;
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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class SpawnCommand extends BaseCommand {
    private static final PermissionCheck SPAWN = HcPermissions.require(
            "command.spawn",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_PLAYER = HcPermissions.require(
            "command.spawn.player",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_PLAYER_QUERY = HcPermissions.require(
            "command.spawn.player.query",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_PLAYER_QUERY_OTHER = HcPermissions.require(
            "command.spawn.player.query.other",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_PLAYER_TP = HcPermissions.require(
            "command.spawn.player.tp",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_PLAYER_TP_OTHER = HcPermissions.require(
            "command.spawn.player.tp.other",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_WORLD = HcPermissions.require(
            "command.spawn.world",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_WORLD_QUERY = HcPermissions.require(
            "command.spawn.world.query",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SPAWN_WORLD_TP = HcPermissions.require(
            "command.spawn.world.tp",
            PermissionLevel.GAMEMASTERS
    );

    private static final DynamicCommandExceptionType SELF_NOT_SET = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.spawn.error.self_not_set"
            )

    );
    private static final Dynamic2CommandExceptionType TARGET_NOT_SET = new Dynamic2CommandExceptionType(
            (source, target) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.spawn.error.target_not_set",
                    Components.player((CommandSourceStack) source, (ServerPlayer) target)
            )
    );

    public SpawnCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, SPAWN);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.literal("player")
                        .requires(Commands.hasPermission(SPAWN_PLAYER))
                        .then(Commands.literal("query")
                                .requires(Commands.hasPermission(SPAWN_PLAYER_QUERY))
                                .executes(ctx -> executePlayerQuery(
                                        ctx,
                                        null
                                ))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .requires(Commands.hasPermission(SPAWN_PLAYER_QUERY_OTHER))
                                        .executes(ctx -> executePlayerQuery(
                                                ctx,
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))
                                )
                        )
                        .then(Commands.literal("tp")
                                .requires(Commands.hasPermission(SPAWN_PLAYER_TP))
                                .executes(ctx -> executePlayerTp(
                                        ctx,
                                        null
                                ))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .requires(Commands.hasPermission(SPAWN_PLAYER_TP_OTHER))
                                        .executes(ctx -> executePlayerTp(
                                                ctx,
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))
                                )
                        )
                )
                .then(Commands.literal("world")
                        .requires(Commands.hasPermission(SPAWN_WORLD))
                        .then(Commands.literal("query")
                                .requires(Commands.hasPermission(SPAWN_WORLD_QUERY))
                                .executes(SpawnCommand::executeWorldQuery)
                        )
                        .then(Commands.literal("tp")
                                .requires(Commands.hasPermission(SPAWN_WORLD_TP))
                                .executes(SpawnCommand::executeWorldTp)
                        )
                );
    }

    private static int executePlayerTp(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable ServerPlayer otherPlayer
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = requirePlayer(source);
        boolean self = otherPlayer == null || otherPlayer == sourcePlayer;
        ServerPlayer target = self ? sourcePlayer : otherPlayer;

        LevelData.RespawnData respawnData = requirePlayerSpawn(source, target, self);
        teleportToRespawn(source, sourcePlayer, respawnData);

        Component message = self
                ? CommandFeedback.successMessage(
                        source,
                        Constants.MOD_ID + ".commands.spawn.player.tp.self"
                )
                : CommandFeedback.successMessage(
                        source,
                        Constants.MOD_ID + ".commands.spawn.player.tp.other",
                        Components.player(source, target)
                );

        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeWorldTp(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        teleportToRespawn(source, player, player.level().getRespawnData());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.spawn.world.tp"
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executePlayerQuery(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable ServerPlayer otherPlayer
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();
        if (otherPlayer == null && sourcePlayer == null) {
            throw CommandSourceStack.ERROR_NOT_PLAYER.create();
        }

        boolean self = otherPlayer == null || otherPlayer == sourcePlayer;
        ServerPlayer target = self ? sourcePlayer : otherPlayer;
        LevelData.RespawnData respawnData = requirePlayerSpawn(source, target, self);

        source.sendSystemMessage(infoComponent(source, respawnData, target.getPlainTextName(), self, true));

        return Command.SINGLE_SUCCESS;
    }

    private static int executeWorldQuery(@NotNull CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        source.sendSystemMessage(infoComponent(
                source,
                source.getLevel().getRespawnData(),
                "",
                false,
                false)
        );

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull LevelData.RespawnData requirePlayerSpawn(
            @NotNull CommandSourceStack source,
            @NotNull ServerPlayer player,
            boolean self
    ) throws CommandSyntaxException {
        ServerPlayer.RespawnConfig respawnConfig = player.getRespawnConfig();
        if (respawnConfig == null) {
            if (self) {
                throw SELF_NOT_SET.create(source);
            }

            throw TARGET_NOT_SET.create(source, player);
        }

        return respawnConfig.respawnData();
    }

    private static void teleportToRespawn(
            @NotNull CommandSourceStack source,
            @NotNull ServerPlayer player,
            @NotNull LevelData.RespawnData respawnData
    ) throws CommandSyntaxException {
        ServerLevel level = LevelUtil.requireLevel(source, respawnData.dimension());

        Vec3 pos = Vec3.atCenterOf(respawnData.pos());
        if (!player.teleportTo(
                level,
                pos.x(),
                pos.y(),
                pos.z(),
                Set.of(),
                respawnData.yaw(),
                respawnData.pitch(),
                false)
        ) {
            throw FAILED_TO_TELEPORT.create(source);
        }
    }

    private static @NotNull Component infoComponent(
            @NotNull CommandSourceStack source,
            @NotNull LevelData.RespawnData respawnData,
            @NotNull String playerName,
            boolean ownSpawn,
            boolean playerSpawn
    ) {
        String secondaryTitle = playerSpawn
                ? playerName
                : TranslationManager.translate(source, Constants.MOD_ID + ".commands.spawn.info.title.world");

        PermissionSet permissions = source.permissions();
        boolean canTeleport = playerSpawn
                ? SPAWN_PLAYER_TP.check(permissions) && (ownSpawn || SPAWN_PLAYER_TP_OTHER.check(permissions))
                : SPAWN_WORLD_TP.check(permissions);
        String command = playerSpawn ? "/spawn player tp" + (ownSpawn ? "" : " " + playerName) : "/spawn world tp";
        Component teleportButton = Components.teleportButton(
                source,
                canTeleport,
                false,
                command
        );

        Vec3 center = Vec3.atCenterOf(respawnData.pos());
        Component x = Component
                .literal("x: ")
                .append(Component
                        .literal(String.valueOf(center.x()))
                        .setStyle(Components.colorStyle(StyleColor.AXIS_X))
                );
        Component y = Component
                .literal("y: ")
                .append(Component
                        .literal(String.valueOf(center.y()))
                        .setStyle(Components.colorStyle(StyleColor.AXIS_Y))
                );
        Component z = Component
                .literal("z: ")
                .append(Component
                        .literal(String.valueOf(center.z()))
                        .setStyle(Components.colorStyle(StyleColor.AXIS_Z))
                );
        Component dimension = new ComponentBuilder(source)
                .appendTranslatable(
                        Constants.MOD_ID + ".common.dimension",
                        Components.colorStyle(StyleColor.LIST_ENTRY)
                )
                .appendLiteral(": ", Components.colorStyle(StyleColor.LIST_ENTRY))
                .appendComponent(Components.dimension(source, respawnData.dimension()))
                .build();

        ComponentBuilder builder = new ComponentBuilder(source)
                .appendComponent(
                        Components.title(TranslationManager.translate(
                                source,
                                Constants.MOD_ID + ".commands.spawn.info.title"),
                                secondaryTitle
                        )
                )
                .appendComponent(Components.intoBulletedListEntry(x))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(y))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(z))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(dimension))
                .appendNewline()
                .appendNewline()
                .appendComponent(teleportButton);

        return builder.build();
    }
}

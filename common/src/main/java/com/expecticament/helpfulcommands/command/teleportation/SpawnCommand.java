package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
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
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

public final class SpawnCommand extends BaseCommand {
    private static final PermissionRequirement SPAWN =
            new PermissionRequirement("command.spawn", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_PLAYER =
            new PermissionRequirement("command.spawn.player", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_PLAYER_QUERY =
            new PermissionRequirement("command.spawn.player.query", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_PLAYER_QUERY_OTHER =
            new PermissionRequirement("command.spawn.player.query.other", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_PLAYER_TP =
            new PermissionRequirement("command.spawn.player.tp", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_PLAYER_TP_OTHER =
            new PermissionRequirement("command.spawn.player.tp.other", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_WORLD =
            new PermissionRequirement("command.spawn.world", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_WORLD_QUERY =
            new PermissionRequirement("command.spawn.world.query", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPAWN_WORLD_TP =
            new PermissionRequirement("command.spawn.world.tp", PermissionLevel.GAMEMASTERS);

    private static final DynamicCommandExceptionType SELF_NOT_SET =
            CommandExceptions.simple(Constants.MOD_ID + ".commands.spawn.error.self_not_set");

    private static final Dynamic2CommandExceptionType TARGET_NOT_SET =
            CommandExceptions.withComponent(Constants.MOD_ID + ".commands.spawn.error.target_not_set");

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
                        .requires(SPAWN_PLAYER.asPredicate())
                        .then(Commands.literal("query")
                                .requires(SPAWN_PLAYER_QUERY.asPredicate())
                                .executes(ctx -> executePlayerQuery(
                                        ctx,
                                        null
                                ))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .requires(SPAWN_PLAYER_QUERY_OTHER.asPredicate())
                                        .executes(ctx -> executePlayerQuery(
                                                ctx,
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))
                                )
                        )
                        .then(Commands.literal("tp")
                                .requires(SPAWN_PLAYER_TP.asPredicate())
                                .executes(ctx -> executePlayerTp(
                                        ctx,
                                        null
                                ))
                                .then(Commands.argument("target", EntityArgument.player())
                                        .requires(SPAWN_PLAYER_TP_OTHER.asPredicate())
                                        .executes(ctx -> executePlayerTp(
                                                ctx,
                                                EntityArgument.getPlayer(ctx, "target")
                                        ))
                                )
                        )
                )
                .then(Commands.literal("world")
                        .requires(SPAWN_WORLD.asPredicate())
                        .then(Commands.literal("query")
                                .requires(SPAWN_WORLD_QUERY.asPredicate())
                                .executes(this::executeWorldQuery)
                        )
                        .then(Commands.literal("tp")
                                .requires(SPAWN_WORLD_TP.asPredicate())
                                .executes(this::executeWorldTp)
                        )
                );
    }

    private int executePlayerTp(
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
                ? CommandFeedback.successMessage(source, getBaseTranslationKey() + ".player.tp.self")
                : CommandFeedback.successMessage(
                        source,
                        getBaseTranslationKey() + ".player.tp.other",
                        Components.player(source, target)
                );

        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private int executeWorldTp(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        teleportToRespawn(source, player, player.level().getRespawnData());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey() + ".world.tp"
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private int executePlayerQuery(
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

    private int executeWorldQuery(@NotNull CommandContext<CommandSourceStack> ctx) {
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

            throw TARGET_NOT_SET.create(source, Components.player(source, player));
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
            throw CommandExceptions.FAILED_TO_TELEPORT.create(source);
        }
    }

    private @NotNull Component infoComponent(
            @NotNull CommandSourceStack source,
            @NotNull LevelData.RespawnData respawnData,
            @NotNull String playerName,
            boolean ownSpawn,
            boolean playerSpawn
    ) {
        String secondaryTitle = playerSpawn
                ? playerName
                : TranslationManager.translate(source, getBaseTranslationKey() + ".info.title.world");

        boolean canTeleport = playerSpawn
                ? SPAWN_PLAYER_TP.check(source) && (ownSpawn || SPAWN_PLAYER_TP_OTHER.check(source))
                : SPAWN_WORLD_TP.check(source);
        String command = playerSpawn ? "/spawn player tp" + (ownSpawn ? "" : " " + playerName) : "/spawn world tp";
        Component teleportButton = Components.teleportButton(
                source,
                canTeleport,
                false,
                command
        );

        Vec3 center = Vec3.atCenterOf(respawnData.pos());

        ComponentBuilder builder = new ComponentBuilder(source)
                .appendComponent(
                        Components.title(TranslationManager.translate(
                                source,
                                getBaseTranslationKey() + ".info.title"),
                                secondaryTitle
                        )
                )
                .appendComponent(Components.locationDetails(source, center, respawnData.dimension()))
                .appendNewline()
                .appendNewline()
                .appendComponent(teleportButton);

        return builder.build();
    }
}

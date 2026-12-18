package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.Set;

public final class DeathposCommand extends BaseCommand {
    private static final PermissionCheck DEATHPOS = HcPermissions.require(
            "command.deathpos",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck DEATHPOS_TP = HcPermissions.require(
            "command.deathpos.tp",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck DEATHPOS_TP_OTHER = HcPermissions.require(
            "command.deathpos.tp.other",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck DEATHPOS_QUERY = HcPermissions.require(
            "command.deathpos.query",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck DEATHPOS_QUERY_OTHER = HcPermissions.require(
            "command.deathpos.query.other",
            PermissionLevel.GAMEMASTERS
    );

    private static final DynamicCommandExceptionType NO_DEATH_POS = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.deathpos.error.no_death_pos.self"
            )
    );
    private static final Dynamic2CommandExceptionType NO_DEATH_POS_OTHER = new Dynamic2CommandExceptionType(
            (source, otherPlayer) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.deathpos.error.no_death_pos.other",
                    Components.player((CommandSourceStack) source, (ServerPlayer) otherPlayer)
            )
    );

    public DeathposCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, DEATHPOS);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.literal("tp")
                        .requires(Commands.hasPermission(DEATHPOS_TP))
                        .executes(ctx -> teleport(ctx, null))
                        .then(Commands.argument("target", EntityArgument.player())
                                .requires(Commands.hasPermission(DEATHPOS_TP_OTHER))
                                .executes(ctx -> teleport(
                                        ctx,
                                        EntityArgument.getPlayer(ctx, "target"))
                                )
                        )
                )
                .then(Commands.literal("query")
                        .requires(Commands.hasPermission(DEATHPOS_QUERY))
                        .executes(ctx -> query(ctx, null))
                        .then(Commands.argument("target", EntityArgument.player())
                                .requires(Commands.hasPermission(DEATHPOS_QUERY_OTHER))
                                .executes(ctx -> query(
                                        ctx,
                                        EntityArgument.getPlayer(ctx, "target"))
                                )
                        )
                );
    }

    private static int query(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable ServerPlayer target
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();
        ServerPlayer player = target != null ? target : sourcePlayer;
        if (player == null) {
            throw CommandSourceStack.ERROR_NOT_PLAYER.create();
        }
        boolean self = player == sourcePlayer;

        GlobalPos deathPos = requireDeathPos(source, player, self);
        Component location = Components.location(source, Vec3.atBottomCenterOf(deathPos.pos()), deathPos.dimension());

        Component message = self
                ? CommandFeedback.successMessage(
                        source,
                        Constants.MOD_ID + ".commands.deathpos.query.self",
                        location)
                : CommandFeedback.successMessage(
                        source,
                        Constants.MOD_ID + ".commands.deathpos.query.other",
                        Components.player(source, player),
                        location
                );

        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static int teleport(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable ServerPlayer target
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = requirePlayer(source);
        ServerPlayer player = target != null ? target : sourcePlayer;
        boolean self = player == sourcePlayer;

        GlobalPos deathPos = requireDeathPos(source, player, self);
        ServerLevel level = LevelUtil.requireLevel(source, deathPos.dimension());

        BlockPos blockPos = deathPos.pos();
        if (!sourcePlayer.teleportTo(
                level,
                blockPos.getX() + 0.5,
                blockPos.getY(),
                blockPos.getZ() + 0.5,
                Set.of(),
                sourcePlayer.getYRot(),
                sourcePlayer.getXRot(),
                false)) {
            throw FAILED_TO_TELEPORT.create(source);
        }

        Component message = self
                ? CommandFeedback.successMessage(
                        source,
                        Constants.MOD_ID + ".commands.deathpos.teleport.self"
                )
                : CommandFeedback.successMessage(
                        source,
                        Constants.MOD_ID + ".commands.deathpos.teleport.other",
                        Components.player(source, player)
                );

        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull GlobalPos requireDeathPos(
            @NotNull CommandSourceStack source,
            @NotNull ServerPlayer player,
            boolean self
    ) throws CommandSyntaxException {
        Optional<GlobalPos> deathPos = player.getLastDeathLocation();
        if (deathPos.isEmpty()) {
            if (self) {
                throw NO_DEATH_POS.create(source);
            }

            throw NO_DEATH_POS_OTHER.create(source, player);
        }

        return deathPos.get();
    }
}

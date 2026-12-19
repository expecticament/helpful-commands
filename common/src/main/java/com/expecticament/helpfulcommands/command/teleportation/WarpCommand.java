package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.api.warp.error.WarpError;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.suggestion.WarpSuggestionProvider;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.warp.WarpPermissions;
import com.expecticament.helpfulcommands.util.LevelUtil;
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
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class WarpCommand extends BaseCommand {
    private static final DynamicCommandExceptionType NOT_INITIALIZED = new DynamicCommandExceptionType((source) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warp.error.not_initialized"
            )
    );
    private static final Dynamic2CommandExceptionType NOT_FOUND = new Dynamic2CommandExceptionType(
            (source, name) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warp.error.not_found",
                    Components.warp(name.toString())
            )
    );
    private static final Dynamic2CommandExceptionType NO_PERMISSION = new Dynamic2CommandExceptionType(
            (source, name) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warp.error.no_permission",
                    Components.warp(name.toString())
            )
    );

    public WarpCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, WarpPermissions.WARP);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.argument("name", StringArgument.word())
                        .suggests(
                                SuggestionProviders.serverOnly(new WarpSuggestionProvider(WarpPermissions::canTeleport))
                        )
                        .executes(ctx -> execute(
                                ctx,
                                StringArgument.getString(ctx, "name"),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(WarpPermissions.WARP_OTHERS))
                                .executes(ctx -> execute(
                                        ctx,
                                        StringArgument.getString(ctx, "name"),
                                        EntityArgument.getEntities(ctx, "targets")
                                ))
                        )
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name,
            @NotNull Collection<? extends Entity> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        Result<HcWarp, WarpError> result = HelpfulCommands.api().getWarpManager().getWarp(name);
        if (result.hasError(WarpError.NOT_INITIALIZED)) {
            throw NOT_INITIALIZED.create(source);
        }
        if (result.hasError(WarpError.NOT_FOUND)) {
            throw NOT_FOUND.create(source, name);
        }

        HcWarp warp = result.getValue();

        if (!WarpPermissions.canTeleport(source.permissions(), warp)) {
            throw NO_PERMISSION.create(source, warp.getName());
        }

        HcLocation location = warp.getLocation();
        ServerLevel level = LevelUtil.requireLevel(source, location);

        CommandFeedback<Entity, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.warp",
                StyleColor.AFFECTED_NEUTRAL
        );

        for (Entity target : targets) {
            if (!teleport(target, location, level)) {
                continue;
            }

            if (target instanceof ServerPlayer player) {
                feedback.track(player, Components.warp(player, warp));
            } else {
                feedback.trackSilently(target);
            }
        }

        if (feedback.isEmpty()) {
            throw FAILED_TO_TELEPORT.create(source);
        }

        Component warpName = Components.warp(source, warp);
        Entity target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.entity(source, target), warpName)
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), warpName);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static boolean teleport(@NotNull Entity entity, @NotNull HcLocation location, @NotNull ServerLevel level) {
        Vec3 position = location.position();
        return entity.teleportTo(
                level,
                position.x(),
                position.y(),
                position.z(),
                Set.of(),
                location.yaw(),
                location.pitch(),
                false
        );
    }
}

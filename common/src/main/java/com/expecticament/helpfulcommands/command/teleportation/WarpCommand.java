package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.suggestion.WarpSuggestionProvider;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.warp.WarpPermissions;
import com.expecticament.helpfulcommands.util.LevelUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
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
import java.util.Set;

public final class WarpCommand extends BaseCommand {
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
                        .executes(ctx -> executeSelf(
                                ctx,
                                StringArgument.getString(ctx, "name"))
                        )
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(WarpPermissions.WARP_OTHERS))
                                .executes(ctx -> executeOthers(
                                        ctx,
                                        StringArgument.getString(ctx, "name"),
                                        EntityArgument.getEntities(ctx, "targets"))
                                )
                        )
                );
    }

    private static int executeSelf(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        HcWarp warp = HelpfulCommands.warpManager().getWarp(name);
        if (warp == null) {
            throw NOT_FOUND.create(source, name);
        }

        if (!WarpPermissions.canTeleport(source.permissions(), warp)) {
            throw NO_PERMISSION.create(source, warp.getName());
        }

        HcLocation location = warp.getLocation();
        ServerLevel level = LevelUtil.requireLevel(source, location);

        if (!teleport(player, location, level)) {
            throw FAILED_TO_TELEPORT.create(source);
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warp.self",
                Components.warp(source, warp)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name,
            @NotNull Collection<? extends Entity> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, name);
        }

        HcWarp warp = HelpfulCommands.warpManager().getWarp(name);
        if (warp == null) {
            throw NOT_FOUND.create(source, name);
        }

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

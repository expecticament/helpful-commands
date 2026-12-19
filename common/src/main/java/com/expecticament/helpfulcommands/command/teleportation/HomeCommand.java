package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.home.error.HomeError;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.suggestion.HomeSuggestionProvider;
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
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;

public final class HomeCommand extends BaseCommand {
    public static final PermissionCheck HOME = HcPermissions.require(
            "command.home",
            PermissionLevel.GAMEMASTERS
    );

    public static final DynamicCommandExceptionType NOT_INITIALIZED = new DynamicCommandExceptionType(
            (source) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.home.error.not_initialized"
            )
    );
    public static final Dynamic2CommandExceptionType NOT_FOUND = new Dynamic2CommandExceptionType(
            (source, name) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.home.error.not_found",
                    Components.home(name.toString())
            )
    );

    public HomeCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, HOME);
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
                                SuggestionProviders.serverOnly(new HomeSuggestionProvider())
                        )
                        .executes(ctx -> execute(
                                ctx,
                                StringArgument.getString(ctx, "name")
                        ))
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        UUID uuid = player.getUUID();

        Result<HcHome, HomeError> result = HelpfulCommands.api().getHomeManager().getHome(uuid, name);
        if (result.hasError(HomeError.NOT_INITIALIZED)) {
            throw NOT_INITIALIZED.create(source);
        }
        if (result.hasError(HomeError.PLAYER_DATA_UNAVAILABLE)) {
            throw PLAYER_DATA_UNAVAILABLE.create(source, Components.player(source, player));
        }
        if (result.hasError(HomeError.NOT_FOUND)) {
            throw NOT_FOUND.create(source, name);
        }

        HcHome home = result.getValue();
        HcLocation location = home.getLocation();
        ServerLevel level = LevelUtil.requireLevel(source, location);

        if (!teleport(player, location, level)) {
            throw FAILED_TO_TELEPORT.create(source);
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.home",
                Components.home(source, home)
        ), true);

        return Command.SINGLE_SUCCESS;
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

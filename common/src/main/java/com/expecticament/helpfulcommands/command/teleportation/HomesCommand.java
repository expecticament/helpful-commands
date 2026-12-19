package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.home.HomeManager;
import com.expecticament.helpfulcommands.api.home.error.HomeError;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.suggestion.HomeSuggestionProvider;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Pagination;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public final class HomesCommand extends BaseCommand {
    private static final PermissionCheck HOMES = HcPermissions.require(
            "command.homes",
            PermissionLevel.GAMEMASTERS
    );

    private static final Dynamic2CommandExceptionType ALREADY_EXISTS = new Dynamic2CommandExceptionType(
            (source, name) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.homes.error.already_exists",
                    Components.home(name.toString())
            )
    );
    private static final Dynamic3CommandExceptionType INVALID_ARGUMENT = new Dynamic3CommandExceptionType(
            (source, name, message) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.homes.error.invalid_argument",
                    Components.home(name.toString()),
                    Component.literal(message.toString()).setStyle(Components.colorStyle(StyleColor.ERROR))
            )
    );
    private static final DynamicCommandExceptionType LIMIT_REACHED = new DynamicCommandExceptionType(
            (source) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.homes.error.limit_reached"
            )
    );

    private static final int LIST_PAGE_SIZE = 16;

    public HomesCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, HOMES);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> list(ctx, 1))
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx, 1))
                        .then(Commands.argument("page", IntegerArgument.integer(1))
                                .executes(ctx -> list(
                                        ctx,
                                        IntegerArgument.getInteger(ctx, "page")
                                ))
                        )
                )
                .then(Commands.literal("info")
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(new HomeSuggestionProvider()))
                                .executes(ctx -> info(
                                        ctx,
                                        StringArgument.getString(ctx, "name")
                                ))
                        )
                )
                .then(Commands.literal("add")
                        .then(Commands.argument("name", StringArgument.word())
                                .executes(ctx -> add(
                                        ctx,
                                        StringArgument.getString(ctx, "name")
                                ))
                        )
                )
                .then(Commands.literal("edit")
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(new HomeSuggestionProvider()))
                                .then(Commands.literal("name")
                                        .then(Commands.argument("new_name", StringArgument.word())
                                                .executes(ctx -> setName(
                                                        ctx,
                                                        StringArgument.getString(ctx, "name"),
                                                        StringArgument.getString(ctx, "new_name")
                                                ))
                                        )
                                )
                                .then(Commands.literal("location")
                                        .executes(ctx -> setLocation(
                                                ctx,
                                                StringArgument.getString(ctx, "name")
                                        ))
                                )
                        )
                )
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(new HomeSuggestionProvider()))
                                .executes(ctx -> remove(
                                        ctx,
                                        StringArgument.getString(ctx, "name")
                                ))
                        )
                );
    }

    private static int list(@NotNull CommandContext<CommandSourceStack> ctx, int page) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        Result<List<HcHome>, HomeError> result = HelpfulCommands.api().getHomeManager().getHomes(player.getUUID());
        if (result.hasError(HomeError.NOT_INITIALIZED)) {
            throw HomeCommand.NOT_INITIALIZED.create(source);
        }
        if (result.hasError(HomeError.PLAYER_DATA_UNAVAILABLE)) {
            throw PLAYER_DATA_UNAVAILABLE.create(source, Components.player(source, player));
        }

        List<HcHome> homes = result.getValue();
        MutableComponent message = Component.empty()
                .append(Components.title(TranslationManager.translate(
                        source,
                        Constants.MOD_ID + ".commands.homes.list"))
                )
                .append(Pagination.of(
                        source,
                        homes,
                        page,
                        LIST_PAGE_SIZE,
                        home -> getHomeListEntry(source, home),
                        "/homes list %d"
                        )
                );

        source.sendSystemMessage(message);

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull Component getHomeListEntry(@NotNull CommandSourceStack source, @NotNull HcHome home) {
        return Component.empty()
                .append(Components.intoBulletedListEntry(Components.home(source, home)))
                .append(" ")
                .append(Components.teleportButton(
                        source,
                        HomeCommand.HOME.check(source.permissions()),
                        true,
                        "/home " + home.getName())
                )
                .append(" ")
                .append(Components.editButton(
                        source,
                        true,
                        true,
                        "/homes edit " + home.getName() + " ")
                )
                .append(" ")
                .append(Components.removeButton(
                        source,
                        true,
                        true,
                        "/homes remove " + home.getName())
                );
    }

    private static int info(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        HcHome home = requireSuccess(
                source,
                HelpfulCommands.api().getHomeManager().getHome(player.getUUID(), name),
                name
        );

        String homeName = home.getName();
        boolean teleportPermission = HomeCommand.HOME.check(source.permissions());

        HcLocation location = home.getLocation();
        Vec3 position = location.position();
        Component x = Component.literal("x: ").append(Components.coordinate(position.x(), StyleColor.AXIS_X));
        Component y = Component.literal("y: ").append(Components.coordinate(position.y(), StyleColor.AXIS_Y));
        Component z = Component.literal("z: ").append(Components.coordinate(position.z(), StyleColor.AXIS_Z));
        Component dimension = new ComponentBuilder(source)
                .appendTranslatable(
                        Constants.MOD_ID + ".common.dimension",
                        Components.colorStyle(StyleColor.LIST_ENTRY)
                )
                .appendLiteral(": ", Components.colorStyle(StyleColor.LIST_ENTRY))
                .appendComponent(Components.dimension(source, location.dimension()))
                .build();

        ComponentBuilder builder = new ComponentBuilder(source).appendComponent(Components.title(
                TranslationManager.translate(source, Constants.MOD_ID + ".commands.homes.info"), homeName)
        );
        builder
                .appendComponent(Components.intoBulletedListEntry(x))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(y))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(z))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(dimension))
                .appendNewline()
                .appendNewline()
                .appendComponent(Components.teleportButton(
                        source,
                        teleportPermission,
                        false,
                        "/home " + homeName)
                )
                .appendWhitespace()
                .appendComponent(Components.editButton(
                        source,
                        true,
                        false,
                        "/homes edit " + homeName + " ")
                )
                .appendWhitespace()
                .appendComponent(Components.removeButton(
                        source,
                        true,
                        false,
                        "/homes remove " + homeName)
                );

        source.sendSystemMessage(builder.build());

        return Command.SINGLE_SUCCESS;
    }

    private static int add(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        UUID uuid = player.getUUID();
        HomeManager manager = HelpfulCommands.api().getHomeManager();
        HcLocation location = getLocation(source);

        Result<HcHome, HomeError> result = manager.addHome(uuid, name, location);
        if (result.hasError(HomeError.ALREADY_EXISTS)) {
            HcHome existing = requireSuccess(source, manager.getHome(uuid, name), name);
            throw ALREADY_EXISTS.create(source, existing.getName());
        }
        HcHome home = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.homes.add",
                Components.home(source, home)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int remove(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        Result<HcHome, HomeError> result = HelpfulCommands.api().getHomeManager().removeHome(player.getUUID(), name);
        HcHome home = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.homes.remove",
                Components.home(home.getName())
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int setName(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name,
            @NotNull String newName
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        HomeManager manager = HelpfulCommands.api().getHomeManager();
        ServerPlayer player = requirePlayer(source);
        UUID uuid = player.getUUID();
        HcHome current = requireSuccess(source, manager.getHome(uuid, name), name);

        String oldName = current.getName();
        Result<HcHome, HomeError> result = manager.setHomeName(uuid, oldName, newName);
        if (result.hasError(HomeError.SAME_NAME)) {
            return 0;
        }
        if (result.hasError(HomeError.ALREADY_EXISTS)) {
            HcHome existing = requireSuccess(source, manager.getHome(uuid, newName), newName);
            throw ALREADY_EXISTS.create(source, existing.getName());
        }

        HcHome home = requireSuccess(source, result, newName);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.homes.edit.name",
                Components.home(oldName),
                Components.home(source, home)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int setLocation(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String name
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        HcLocation location = getLocation(source);
        Result<HcHome, HomeError> result = HelpfulCommands.api().getHomeManager().setHomeLocation(
                player.getUUID(),
                name,
                location
        );
        HcHome home = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.homes.edit.location",
                Components.home(source, home),
                Components.location(source, location.position(), location.dimension())
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull HcLocation getLocation(@NotNull CommandSourceStack source) {
        Vec3 pos = source.getPosition();
        Vec2 rot = source.getRotation();
        ServerLevel level = source.getLevel();

        return new HcLocation(level.dimension(), pos, rot.y, rot.x);
    }

    private static @NotNull HcHome requireSuccess(
            @NotNull CommandSourceStack source,
            @NotNull Result<HcHome, HomeError> result,
            @NotNull String name
    ) throws CommandSyntaxException {
        if (result.isSuccess()) {
            return result.getValue();
        }

        ServerPlayer player = requirePlayer(source);
        HomeError error = result.getError();
        throw switch (error) {
            case NOT_INITIALIZED -> HomeCommand.NOT_INITIALIZED.create(source);
            case PLAYER_DATA_UNAVAILABLE -> PLAYER_DATA_UNAVAILABLE.create(source, Components.player(source, player));
            case PLAYER_DATA_SAVE_FAILED -> PLAYER_DATA_SAVE_FAILED.create(source, Components.player(source, player));
            case NOT_FOUND -> HomeCommand.NOT_FOUND.create(source, name);
            case ALREADY_EXISTS -> ALREADY_EXISTS.create(source, name);
            case SAME_NAME -> throw new IllegalStateException(result.getMessage());
            case INVALID_ARGUMENT -> INVALID_ARGUMENT.create(source, name, result.getMessage());
            case LIMIT_REACHED -> LIMIT_REACHED.create(source);
        };
    }
}

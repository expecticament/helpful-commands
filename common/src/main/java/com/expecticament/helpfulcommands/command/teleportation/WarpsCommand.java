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
import com.expecticament.helpfulcommands.integration.LuckPermsIntegration;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Pagination;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.warp.WarpManagerImpl;
import com.expecticament.helpfulcommands.warp.WarpPermissions;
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
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class WarpsCommand extends BaseCommand {
    private static final DynamicCommandExceptionType NOT_INITIALIZED = new DynamicCommandExceptionType((source) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warps.error.not_initialized"
            )
    );
    private static final Dynamic3CommandExceptionType INVALID_ARGUMENT = new Dynamic3CommandExceptionType((source, name, message) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warps.error.invalid_argument",
                    Components.warp(name.toString()),
                    Component.literal(message.toString()).setStyle(Components.colorStyle(StyleColor.ERROR))
            )
    );
    private static final Dynamic2CommandExceptionType NOT_FOUND = new Dynamic2CommandExceptionType((source, name) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warp.error.not_found",
                    Components.warp(name.toString())
            )
    );
    private static final Dynamic2CommandExceptionType ALREADY_EXISTS = new Dynamic2CommandExceptionType((source, name) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warps.error.already_exists",
                    Components.warp(name.toString())
            )
    );
    private static final Dynamic2CommandExceptionType SAME_NAME = new Dynamic2CommandExceptionType((source, name) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warps.error.same_name",
                    Components.warp(name.toString())
            )
    );
    private static final Dynamic2CommandExceptionType NO_PERMISSION_INFO = new Dynamic2CommandExceptionType((source, name) ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.warps.error.no_permission.info",
                    Components.warp(name.toString())
            )
    );

    private static final int LIST_PAGE_SIZE = 16;

    public WarpsCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, WarpPermissions.WARPS);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .executes(ctx -> list(ctx, 1))
                .then(Commands.literal("list")
                        .executes(ctx -> list(ctx, 1))
                        .then(Commands.argument("page", IntegerArgument.integer(1))
                                .executes(ctx -> list(ctx, IntegerArgument.getInteger(ctx, "page")))
                        )
                )
                .then(Commands.literal("info")
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(new WarpSuggestionProvider(WarpPermissions::canViewInfo)))
                                .executes(ctx -> info(ctx, StringArgument.getString(ctx, "name")))
                        )
                )
                .then(Commands.literal("add")
                        .requires(Commands.hasPermission(WarpPermissions.WARPS_ADD))
                        .then(Commands.argument("name", StringArgument.word())
                                .executes(ctx -> add(ctx, StringArgument.getString(ctx, "name"), null, null, null))
                                .then(Commands.argument("position", Vec3Argument.vec3())
                                        .executes(ctx -> add(ctx, StringArgument.getString(ctx, "name"), Vec3Argument.getVec3(ctx, "position"), null, null))
                                        .then(Commands.argument("rotation", RotationArgument.rotation())
                                                .executes(ctx -> add(ctx, StringArgument.getString(ctx, "name"), Vec3Argument.getVec3(ctx, "position"), RotationArgument.getRotation(ctx, "rotation"), null))
                                                .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                        .executes(ctx -> add(ctx, StringArgument.getString(ctx, "name"), Vec3Argument.getVec3(ctx, "position"), RotationArgument.getRotation(ctx, "rotation"), DimensionArgument.getDimension(ctx, "dimension")))
                                                )
                                        )
                                )
                        )
                )
                .then(Commands.literal("edit")
                        .requires(Commands.hasPermission(WarpPermissions.WARPS_EDIT))
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(new WarpSuggestionProvider((_, _) -> true)))
                                .then(Commands.literal("name")
                                        .then(Commands.argument("new_name", StringArgument.word())
                                                .executes(ctx -> setName(ctx, StringArgument.getString(ctx, "name"), StringArgument.getString(ctx, "new_name")))
                                        )
                                )
                                .then(Commands.literal("description")
                                        .executes(ctx -> setDescription(ctx, StringArgument.getString(ctx, "name"), ""))
                                        .then(Commands.argument("new_description", StringArgument.greedyString())
                                                .executes(ctx -> setDescription(ctx, StringArgument.getString(ctx, "name"), StringArgument.getString(ctx, "new_description")))
                                        )
                                )
                                .then(Commands.literal("location")
                                        .executes(ctx -> setLocation(ctx, StringArgument.getString(ctx, "name"), null, null, null))
                                        .then(Commands.argument("position", Vec3Argument.vec3())
                                                .executes(ctx -> setLocation(ctx, StringArgument.getString(ctx, "name"), Vec3Argument.getVec3(ctx, "position"), null, null))
                                                .then(Commands.argument("rotation", RotationArgument.rotation())
                                                        .executes(ctx -> setLocation(ctx, StringArgument.getString(ctx, "name"), Vec3Argument.getVec3(ctx, "position"), RotationArgument.getRotation(ctx, "rotation"), null))
                                                        .then(Commands.argument("dimension", DimensionArgument.dimension())
                                                                .executes(ctx -> setLocation(ctx, StringArgument.getString(ctx, "name"), Vec3Argument.getVec3(ctx, "position"), RotationArgument.getRotation(ctx, "rotation"), DimensionArgument.getDimension(ctx, "dimension")))
                                                        )
                                                )
                                        )
                                )
                                .then(Commands.literal("restricted")
                                        .then(Commands.argument("restricted", BooleanArgument.bool())
                                                .executes(ctx -> setRestricted(ctx, StringArgument.getString(ctx, "name"), BooleanArgument.getBool(ctx, "restricted")))
                                        )
                                )
                        )
                )
                .then(Commands.literal("remove")
                        .requires(Commands.hasPermission(WarpPermissions.WARPS_REMOVE))
                        .then(Commands.argument("name", StringArgument.word())
                                .suggests(SuggestionProviders.serverOnly(new WarpSuggestionProvider((_, _) -> true)))
                                .executes(ctx -> remove(ctx, StringArgument.getString(ctx, "name")))
                        )
                );
    }

    private static int list(@NotNull CommandContext<CommandSourceStack> ctx, int page) {
        CommandSourceStack source = ctx.getSource();
        boolean editPermission = WarpPermissions.WARPS_EDIT.check(source.permissions());
        boolean removePermission = WarpPermissions.WARPS_REMOVE.check(source.permissions());

        List<HcWarp> warps = new ArrayList<>(HelpfulCommands.warpManager().getWarps());
        if (!editPermission) {
            warps.removeIf(warp -> !WarpPermissions.canViewInfo(source.permissions(), warp));
        }

        MutableComponent message = Component.empty()
                .append(Components.title(TranslationManager.translate(source, Constants.MOD_ID + ".commands.warps.list")))
                .append(Pagination.of(
                        source,
                        warps,
                        page,
                        LIST_PAGE_SIZE,
                        warp -> getWarpListEntry(source, warp, editPermission, removePermission),
                        "/warps list %d"
                        )
                );

        source.sendSystemMessage(message);

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull Component getWarpListEntry(@NotNull CommandSourceStack source, @NotNull HcWarp warp, boolean editPermission, boolean removePermission) {
        return Component.empty()
                .append(Components.intoBulletedListEntry(Components.warp(source, warp)))
                .append(" ")
                .append(Components.teleportButton(source, WarpPermissions.canTeleport(source.permissions(), warp), true, "/warp " + warp.getName()))
                .append(" ")
                .append(Components.editButton(source, editPermission, true, "/warps edit " + warp.getName() + " "))
                .append(" ")
                .append(Components.removeButton(source, removePermission, true, "/warps remove " + warp.getName()));
    }

    private static int info(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        HcWarp warp = HelpfulCommands.warpManager().getWarp(name);
        if (warp == null) {
            throw NOT_FOUND.create(source, name);
        }

        if (!WarpPermissions.canViewInfo(source.permissions(), warp)) {
            throw NO_PERMISSION_INFO.create(source, warp.getName());
        }

        String warpName = warp.getName();
        boolean editPermission = WarpPermissions.WARPS_EDIT.check(source.permissions());
        boolean teleportPermission = WarpPermissions.canTeleport(source.permissions(), warp);
        boolean removePermission = WarpPermissions.WARPS_REMOVE.check(source.permissions());

        HcLocation location = warp.getLocation();
        Vec3 position = location.position();
        Component x = Component.literal("x: ").append(Components.coordinate(position.x(), StyleColor.AXIS_X));
        Component y = Component.literal("y: ").append(Components.coordinate(position.y(), StyleColor.AXIS_Y));
        Component z = Component.literal("z: ").append(Components.coordinate(position.z(), StyleColor.AXIS_Z));
        Component dimension = new ComponentBuilder(source)
                .appendTranslatable(Constants.MOD_ID + ".common.dimension", Components.colorStyle(StyleColor.LIST_ENTRY))
                .appendLiteral(": ", Components.colorStyle(StyleColor.LIST_ENTRY))
                .appendComponent(Components.dimension(source, location.dimension()))
                .build();

        ComponentBuilder builder = new ComponentBuilder(source).appendComponent(Components.title(TranslationManager.translate(source, Constants.MOD_ID + ".commands.warps.info"), name));
        String description = warp.getDescription();
        if (!description.isBlank()) {
            Component descriptionComponent = new ComponentBuilder(source)
                    .appendTranslatable(Constants.MOD_ID + ".common.description", Components.colorStyle(StyleColor.LIST_ENTRY))
                    .appendLiteral(": ", Components.colorStyle(StyleColor.LIST_ENTRY))
                    .appendLiteral(description)
                    .appendNewline()
                    .build();
            builder.appendComponent(Components.intoBulletedListEntry(descriptionComponent));
        }
        builder
                .appendComponent(Components.intoBulletedListEntry(x))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(y))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(z))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(dimension))
                .appendNewline();
        if (editPermission) {
            boolean usesLuckPerms = LuckPermsIntegration.isEnabled();
            Identifier permissionIdentifier = warp.getPermissionId();
            String permissionId = permissionIdentifier.getNamespace() + "." + permissionIdentifier.getPath();
            HoverEvent hoverEvent = new HoverEvent.ShowText(
                    new ComponentBuilder(source)
                            .appendTranslatable(
                                    "%s.commands.warps.info.restricted.%s.hover".formatted(
                                            Constants.MOD_ID,
                                            usesLuckPerms ? "permission" : "op_level"
                                    ),
                                    falseComponent(null, null),
                                    trueComponent(null, null),
                                    Component.literal(permissionId).setStyle(Components.colorStyle(StyleColor.PRIMARY))
                            )
                            .build()
            );
            ClickEvent clickEvent = usesLuckPerms
                    ? new ClickEvent.CopyToClipboard(permissionId)
                    : null;
            Component restrictedComponent = new ComponentBuilder(source)
                    .appendTranslatable(
                            Constants.MOD_ID + ".commands.warps.info.restricted",
                            Components.colorStyle(StyleColor.LIST_ENTRY),
                            warp.isRestricted() ? trueComponent(hoverEvent, clickEvent) : falseComponent(hoverEvent, clickEvent)
                    )
                    .appendNewline()
                    .build();
            builder.appendComponent(Components.intoBulletedListEntry(restrictedComponent));
        }
        builder
                .appendNewline()
                .appendComponent(Components.teleportButton(source, teleportPermission, false, "/warp " + warpName))
                .appendWhitespace()
                .appendComponent(Components.editButton(source, editPermission, false, "/warps edit " + warpName + " "))
                .appendWhitespace()
                .appendComponent(Components.removeButton(source, removePermission, false, "/warps remove " + warpName));

        source.sendSystemMessage(builder.build());

        return Command.SINGLE_SUCCESS;
    }

    private static int add(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name, @Nullable Vec3 position, @Nullable Coordinates rotation, @Nullable ServerLevel dimension) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        WarpManagerImpl manager = HelpfulCommands.warpManager();
        HcLocation location = getLocation(source, position, rotation, dimension);

        Result<HcWarp, WarpError> result = manager.addWarp(name, location);
        if (result.getError() == WarpError.ALREADY_EXISTS) {
            HcWarp existing = manager.getWarp(name);
            throw ALREADY_EXISTS.create(source, existing != null ? existing.getName() : name);
        }

        HcWarp warp = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warps.add",
                Components.warp(source, warp)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int remove(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Result<HcWarp, WarpError> result = HelpfulCommands.warpManager().removeWarp(name);
        HcWarp warp = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warps.remove",
                Components.warp(warp.getName())
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int setName(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name, @NotNull String newName) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        WarpManagerImpl manager = HelpfulCommands.warpManager();
        HcWarp current = manager.getWarp(name);
        if (current == null) {
            throw NOT_FOUND.create(source, name);
        }

        String oldName = current.getName();
        Result<HcWarp, WarpError> result = manager.setWarpName(oldName, newName);
        if (result.getError() == WarpError.ALREADY_EXISTS) {
            HcWarp existing = manager.getWarp(newName);
            throw ALREADY_EXISTS.create(source, existing != null ? existing.getName() : newName);
        }

        HcWarp warp = requireSuccess(source, result, newName);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warps.edit.name",
                Components.warp(oldName),
                Components.warp(source, warp)
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int setDescription(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name, @NotNull String description) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Result<HcWarp, WarpError> result = HelpfulCommands.warpManager().setWarpDescription(name, description);
        HcWarp warp = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warps.edit.description" + (warp.getDescription().isBlank() ? ".removed" : ""),
                Components.warp(source, warp),
                Component.literal(warp.getDescription()).setStyle(Components.colorStyle(StyleColor.PRIMARY))
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int setLocation(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name, @Nullable Vec3 position, @Nullable Coordinates rotation, @Nullable ServerLevel dimension) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        HcWarp existing = HelpfulCommands.warpManager().getWarp(name);
        if (existing == null) {
            throw NOT_FOUND.create(source, name);
        }

        HcLocation location = getLocation(source, position, rotation, dimension);
        Result<HcWarp, WarpError> result = HelpfulCommands.warpManager().setWarpLocation(name, location);
        HcWarp warp = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warps.edit.location",
                Components.warp(source, warp),
                Components.location(source, location.position(), location.dimension())
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static int setRestricted(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull String name, boolean restricted) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        Result<HcWarp, WarpError> result = HelpfulCommands.warpManager().setWarpRestricted(name, restricted);
        HcWarp warp = requireSuccess(source, result, name);

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.warps.edit.restricted",
                Components.warp(source, warp),
                Component.literal(String.valueOf(restricted)).setStyle(Components.colorStyle(StyleColor.PRIMARY))
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static @NotNull HcLocation getLocation(@NotNull CommandSourceStack source, @Nullable Vec3 position, @Nullable Coordinates rotation, @Nullable ServerLevel dimension) {
        Vec3 pos = position != null ? position : source.getPosition();
        Vec2 rot = rotation != null ? rotation.getRotation(source) : source.getRotation();
        ServerLevel level = dimension != null ? dimension : source.getLevel();

        return new HcLocation(level.dimension(), pos, rot.y, rot.x);
    }

    private static @NotNull Component trueComponent(@Nullable HoverEvent hoverEvent, @Nullable ClickEvent clickEvent) {
        return Component.literal("true").setStyle(Components.colorStyle(StyleColor.RESTRICTED).withHoverEvent(hoverEvent).withClickEvent(clickEvent));
    }

    private static @NotNull Component falseComponent(@Nullable HoverEvent hoverEvent, @Nullable ClickEvent clickEvent) {
        return Component.literal("false").setStyle(Components.colorStyle(StyleColor.UNRESTRICTED).withHoverEvent(hoverEvent).withClickEvent(clickEvent));
    }

    private static @NotNull HcWarp requireSuccess(@NotNull CommandSourceStack source, @NotNull Result<HcWarp, WarpError> result, @NotNull String name) throws CommandSyntaxException {
        if (result.isSuccess()) {
            return Objects.requireNonNull(result.getValue());
        }

        WarpError error = Objects.requireNonNull(result.getError());
        throw switch (error) {
            case NOT_INITIALIZED -> NOT_INITIALIZED.create(source);
            case NOT_FOUND -> NOT_FOUND.create(source, name);
            case ALREADY_EXISTS -> ALREADY_EXISTS.create(source, name);
            case SAME_NAME -> SAME_NAME.create(source, name);
            case INVALID_ARGUMENT -> INVALID_ARGUMENT.create(source, name, result.getMessage());
        };
    }
}

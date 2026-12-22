package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.home.error.HomeError;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

final class HomeExceptions {
    private static final String PREFIX = Constants.MOD_ID + ".commands.";

    static final DynamicCommandExceptionType NOT_INITIALIZED =
            CommandExceptions.simple(PREFIX + "home.error.not_initialized");

    static final Dynamic2CommandExceptionType NOT_FOUND =
            CommandExceptions.withComponent(PREFIX + "home.error.not_found");

    static final DynamicCommandExceptionType LIMIT_REACHED =
            CommandExceptions.simple(PREFIX + "homes.error.limit_reached");

    static final Dynamic2CommandExceptionType ALREADY_EXISTS =
            CommandExceptions.withComponent(PREFIX + "homes.error.already_exists");

    static final Dynamic3CommandExceptionType INVALID_ARGUMENT = CommandExceptions.withTwoComponents(
            PREFIX + "homes.error.invalid_argument"
    );

    private HomeExceptions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    static @NotNull HcHome requireSuccess(
            @NotNull CommandSourceStack source,
            @NotNull Result<HcHome, HomeError> result,
            @NotNull String name
    ) throws CommandSyntaxException {
        if (result.isSuccess()) {
            return result.getValue();
        }

        ServerPlayer player = source.getPlayerOrException();

        HomeError error = result.getError();
        throw switch (error) {
            case NOT_INITIALIZED -> NOT_INITIALIZED.create(source);
            case PLAYER_DATA_UNAVAILABLE ->
                    CommandExceptions.PLAYER_DATA_UNAVAILABLE.create(source, Components.player(source, player));
            case PLAYER_DATA_SAVE_FAILED ->
                    CommandExceptions.PLAYER_DATA_SAVE_FAILED.create(source, Components.player(source, player));
            case NOT_FOUND -> NOT_FOUND.create(source, Components.home(name));
            case ALREADY_EXISTS -> ALREADY_EXISTS.create(source, Components.home(name));
            case SAME_NAME -> throw new IllegalStateException(result.getMessage());
            case INVALID_ARGUMENT -> INVALID_ARGUMENT.create(
                    source,
                    Components.home(name),
                    Component.literal(result.getMessage()).setStyle(Components.colorStyle(StyleColor.ERROR))
            );
            case LIMIT_REACHED -> LIMIT_REACHED.create(source);
        };
    }
}

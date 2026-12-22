package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.api.warp.error.WarpError;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

final class WarpExceptions {
    private static final String PREFIX = Constants.MOD_ID + ".commands.";

    static final DynamicCommandExceptionType NOT_INITIALIZED =
            CommandExceptions.simple(PREFIX + "warp.error.not_initialized");

    static final Dynamic2CommandExceptionType NOT_FOUND =
            CommandExceptions.withComponent(PREFIX + "warp.error.not_found");

    static final Dynamic2CommandExceptionType NO_PERMISSION =
            CommandExceptions.withComponent(PREFIX + "warp.error.no_permission");

    static final Dynamic2CommandExceptionType ALREADY_EXISTS =
            CommandExceptions.withComponent(PREFIX + "warps.error.already_exists");

    static final Dynamic2CommandExceptionType NO_PERMISSION_INFO =
            CommandExceptions.withComponent(PREFIX + "warps.error.no_permission.info");

    static final Dynamic3CommandExceptionType INVALID_ARGUMENT = CommandExceptions.withTwoComponents(
            PREFIX + "warps.error.invalid_argument"
    );

    private WarpExceptions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    static @NotNull HcWarp requireSuccess(
            @NotNull CommandSourceStack source,
            @NotNull Result<HcWarp, WarpError> result,
            @NotNull String name
    ) throws CommandSyntaxException {
        if (result.isSuccess()) {
            return result.getValue();
        }

        WarpError error = result.getError();
        throw switch (error) {
            case NOT_INITIALIZED -> NOT_INITIALIZED.create(source);
            case NOT_FOUND -> NOT_FOUND.create(source, Components.warp(name));
            case ALREADY_EXISTS -> ALREADY_EXISTS.create(source, Components.warp(name));
            case SAME_NAME -> throw new IllegalStateException(result.getMessage());
            case INVALID_ARGUMENT -> INVALID_ARGUMENT.create(
                    source,
                    Components.warp(name),
                    Component.literal(result.getMessage()).setStyle(Components.colorStyle(StyleColor.ERROR))
            );
        };
    }
}

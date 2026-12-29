package com.expecticament.helpfulcommands.command;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public final class CommandExceptions {
    public static final DynamicCommandExceptionType TARGET_MUST_BE_OTHER_PLAYER =
            simple(Constants.MOD_ID + ".error.target_must_be_other_player");

    public static final DynamicCommandExceptionType NO_ITEMS_FOUND =
            simple(Constants.MOD_ID + ".error.no_items_found");

    public static final DynamicCommandExceptionType EMPTY_MAIN_HAND =
            simple(Constants.MOD_ID + ".error.empty_main_hand");

    public static final DynamicCommandExceptionType FAILED_TO_TELEPORT =
            simple(Constants.MOD_ID + ".error.failed_to_teleport");

    public static final Dynamic2CommandExceptionType RANGE_EXCEEDED =
            withComponent(Constants.MOD_ID + ".error.range_exceeded");

    public static final Dynamic2CommandExceptionType MULTIPLIER_EXCEEDED =
            withComponent(Constants.MOD_ID + ".error.multiplier_exceeded");

    public static final Dynamic2CommandExceptionType POWER_EXCEEDED =
            withComponent(Constants.MOD_ID + ".error.power_exceeded");

    public static final Dynamic2CommandExceptionType PLAYER_DATA_UNAVAILABLE =
            withComponent(Constants.MOD_ID + ".error.player_data_unavailable");

    public static final Dynamic2CommandExceptionType PLAYER_DATA_SAVE_FAILED =
            withComponent(Constants.MOD_ID + ".error.player_data_save_failed");

    private CommandExceptions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull DynamicCommandExceptionType simple(@NotNull String translationKey) {
        return new DynamicCommandExceptionType(source ->
                CommandFeedback.errorMessage((CommandSourceStack) source, translationKey)
        );
    }

    public static @NotNull Dynamic2CommandExceptionType withComponent(@NotNull String translationKey) {
        return new Dynamic2CommandExceptionType((source, component) ->
                CommandFeedback.errorMessage((CommandSourceStack) source, translationKey, (Component) component)
        );
    }

    public static @NotNull Dynamic3CommandExceptionType withTwoComponents(@NotNull String translationKey) {
        return new Dynamic3CommandExceptionType((source, component1, component2) ->
                CommandFeedback.errorMessage(
                        (CommandSourceStack) source,
                        translationKey,
                        (Component) component1,
                        (Component) component2
                )
        );
    }
}

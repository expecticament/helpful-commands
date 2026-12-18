package com.expecticament.helpfulcommands.util;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public final class LevelUtil {
    private static final Dynamic2CommandExceptionType UNKNOWN_DIMENSION = new Dynamic2CommandExceptionType(
            (source, dimension) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".error.unknown_dimension",
                    (Component) dimension
            )
    );

    private LevelUtil() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull ServerLevel requireLevel(
            @NotNull CommandSourceStack source,
            @NotNull HcLocation location
    ) throws CommandSyntaxException {
        return requireLevel(source, location.dimension());
    }

    public static @NotNull ServerLevel requireLevel(
            @NotNull CommandSourceStack source,
            @NotNull ResourceKey<Level> levelResourceKey
    ) throws CommandSyntaxException {
        ServerLevel level = source.getServer().getLevel(levelResourceKey);
        if (level == null) {
            throw UNKNOWN_DIMENSION.create(source, Components.dimension(source, levelResourceKey));
        }

        return level;
    }
}

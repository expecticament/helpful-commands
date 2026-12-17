package com.expecticament.helpfulcommands.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.jetbrains.annotations.NotNull;

public final class GameRulesUtil {
    private GameRulesUtil() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull <T> T getRuleValue(@NotNull ServerLevel serverLevel, @NotNull GameRule<T> gameRule) {
        return serverLevel.getGameRules().get(gameRule);
    }

    public static boolean isCommandFeedbackEnabled(@NotNull ServerLevel serverLevel) {
        return getRuleValue(serverLevel, GameRules.SEND_COMMAND_FEEDBACK);
    }
}

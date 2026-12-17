package com.expecticament.helpfulcommands.platform.services;

import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.platform.PlatformType;
import org.jetbrains.annotations.NotNull;

public interface IPlatformHelper {
    /**
     * Gets the type of the current platform.
     *
     * @return the type of the current platform
     */
    @NotNull PlatformType getPlatformType();

    /**
     * Gets the mod version.
     *
     * @return the mod version
     */
    @NotNull String getModVersion();

    /**
     * Checks if a mod with the given id is loaded.
     *
     * @param modId the mod to check if it is loaded
     * @return {@code true} if the mod is loaded, {@code false} otherwise
     */
    boolean isModLoaded(String modId);

    /**
     * Gets the current environment type.
     *
     * @return the environment type ({@link EnvironmentType#DEDICATED} or {@link EnvironmentType#INTEGRATED})
     */
    @NotNull EnvironmentType getEnvironmentType();

    /**
     * Check if the game is currently in a development environment.
     *
     * @return {@code true} if in a development environment, {@code false} otherwise
     */
    boolean isDevelopmentEnvironment();
}
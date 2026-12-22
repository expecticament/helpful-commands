package com.expecticament.helpfulcommands.platform.services;

import com.expecticament.helpfulcommands.api.platform.Platform;
import org.jetbrains.annotations.NotNull;

public interface IPlatformHelper extends Platform {
    /**
     * Gets the mod version.
     *
     * @return the mod version
     */
    @NotNull String getModVersion();

    /**
     * Checks if a mod with the given ID is loaded.
     *
     * @param modId the mod ID to check
     * @return {@code true} if the mod is loaded, {@code false} otherwise
     */
    boolean isModLoaded(@NotNull String modId);
}

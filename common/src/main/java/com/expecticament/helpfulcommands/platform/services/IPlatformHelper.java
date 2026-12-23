package com.expecticament.helpfulcommands.platform.services;

import com.expecticament.helpfulcommands.api.platform.Platform;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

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

    @NotNull Predicate<CommandSourceStack> createCommandRequirement(
            @NotNull BiPredicate<@Nullable UUID, PermissionSet> check
    );
}

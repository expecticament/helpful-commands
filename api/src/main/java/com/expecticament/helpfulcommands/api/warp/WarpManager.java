package com.expecticament.helpfulcommands.api.warp;

import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.api.warp.error.WarpError;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface WarpManager {
    @NotNull List<HcWarp> getWarps();

    @Nullable HcWarp getWarp(@NotNull String name);

    @NotNull Result<HcWarp, WarpError> addWarp(
            @NotNull String name,
            @NotNull String description,
            @NotNull HcLocation location,
            boolean restricted
    );

    default @NotNull Result<HcWarp, WarpError> addWarp(
            @NotNull String name,
            @NotNull String description,
            @NotNull HcLocation location
    ) {
        return addWarp(name, description, location, false);
    }

    default @NotNull Result<HcWarp, WarpError> addWarp(
            @NotNull String name,
            @NotNull HcLocation location
    ) {
        return addWarp(name, "", location, false);
    }

    @NotNull Result<HcWarp, WarpError> removeWarp(@NotNull String name);

    @NotNull Result<HcWarp, WarpError> setWarpName(
            @NotNull String name,
            @NotNull String newName
    );

    @NotNull Result<HcWarp, WarpError> setWarpDescription(
            @NotNull String name,
            @NotNull String description
    );

    @NotNull Result<HcWarp, WarpError> setWarpLocation(
            @NotNull String name,
            @NotNull HcLocation location
    );

    @NotNull Result<HcWarp, WarpError> setWarpRestricted(
            @NotNull String name,
            boolean restricted
    );
}

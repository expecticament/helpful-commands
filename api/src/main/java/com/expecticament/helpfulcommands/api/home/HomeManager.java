package com.expecticament.helpfulcommands.api.home;

import com.expecticament.helpfulcommands.api.home.error.HomeError;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.Result;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

public interface HomeManager {
    @NotNull Result<List<HcHome>, HomeError> getHomes(@NotNull UUID uuid);

    @NotNull Result<HcHome, HomeError> getHome(@NotNull UUID uuid, @NotNull String name);

    @NotNull Result<HcHome, HomeError> addHome(
            @NotNull UUID uuid,
            @NotNull String name,
            @NotNull HcLocation location
    );

    @NotNull Result<HcHome, HomeError> removeHome(
            @NotNull UUID uuid,
            @NotNull String name
    );

    @NotNull Result<HcHome, HomeError> setHomeName(
            @NotNull UUID uuid,
            @NotNull String name,
            @NotNull String newName
    );

    @NotNull Result<HcHome, HomeError> setHomeLocation(
            @NotNull UUID uuid,
            @NotNull String name,
            @NotNull HcLocation location
    );
}

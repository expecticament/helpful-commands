package com.expecticament.helpfulcommands.api.platform;

import org.jetbrains.annotations.NotNull;

public interface Platform {
    @NotNull PlatformType getType();

    @NotNull EnvironmentType getEnvironmentType();

    boolean isDevelopmentEnvironment();

    default boolean isDedicatedEnvironment() {
        return getEnvironmentType() == EnvironmentType.DEDICATED;
    }
}
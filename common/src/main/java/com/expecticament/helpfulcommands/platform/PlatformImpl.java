package com.expecticament.helpfulcommands.platform;

import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.platform.Platform;
import com.expecticament.helpfulcommands.api.platform.PlatformType;
import org.jetbrains.annotations.NotNull;

public final class PlatformImpl implements Platform {
    @Override
    public @NotNull PlatformType getType() {
        return Services.PLATFORM.getPlatformType();
    }

    @Override
    public @NotNull EnvironmentType getEnvironmentType() {
        return Services.PLATFORM.getEnvironmentType();
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return Services.PLATFORM.isDevelopmentEnvironment();
    }
}

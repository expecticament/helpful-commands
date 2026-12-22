package com.expecticament.helpfulcommands.platform;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.platform.PlatformType;
import com.expecticament.helpfulcommands.platform.services.IPlatformHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.NotNull;

public final class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public @NotNull PlatformType getType() {
        return PlatformType.FABRIC;
    }

    @Override
    public @NotNull String getModVersion() {
        return FabricLoader.getInstance()
                .getModContainer(Constants.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    @Override
    public boolean isModLoaded(@NotNull String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public @NotNull EnvironmentType getEnvironmentType() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER
                ? EnvironmentType.DEDICATED
                : EnvironmentType.INTEGRATED;
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }
}

package com.expecticament.helpfulcommands.platform;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.platform.PlatformType;
import com.expecticament.helpfulcommands.platform.services.IPlatformHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import org.jetbrains.annotations.NotNull;

public final class NeoForgePlatformHelper implements IPlatformHelper {
    @Override
    public @NotNull PlatformType getType() {
        return PlatformType.NEO_FORGE;
    }

    @Override
    public @NotNull String getModVersion() {
        return ModList.get()
                .getModContainerById(Constants.MOD_ID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("unknown");
    }

    @Override
    public boolean isModLoaded(@NotNull String modId) {
        return ModList.get().isLoaded(modId);
    }

    @Override
    public @NotNull EnvironmentType getEnvironmentType() {
        return FMLLoader.getCurrent().getDist() == Dist.DEDICATED_SERVER
                ? EnvironmentType.DEDICATED
                : EnvironmentType.INTEGRATED;
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLLoader.getCurrent().isProduction();
    }
}
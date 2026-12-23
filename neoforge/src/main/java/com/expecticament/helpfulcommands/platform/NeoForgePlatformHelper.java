package com.expecticament.helpfulcommands.platform;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.platform.PlatformType;
import com.expecticament.helpfulcommands.platform.services.IPlatformHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.server.permission.handler.NeoPermissionProviderCheck;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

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

    @Override
    public @NotNull Predicate<CommandSourceStack> createCommandRequirement(
            @NotNull BiPredicate<@Nullable UUID, PermissionSet> check
    ) {
        return new NeoPermissionProviderCheck<>(permissionSetSupplier -> {
            ServerPlayer player = permissionSetSupplier.player();
            return check.test(player != null ? player.getUUID() : null, permissionSetSupplier.permissions());
        });
    }
}

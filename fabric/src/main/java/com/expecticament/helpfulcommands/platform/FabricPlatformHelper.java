package com.expecticament.helpfulcommands.platform;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.platform.PlatformType;
import com.expecticament.helpfulcommands.platform.services.IPlatformHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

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

    @Override
    public @NotNull Predicate<CommandSourceStack> createCommandRequirement(
            @NotNull BiPredicate<@Nullable UUID, PermissionSet> check
    ) {
        return PermissionPredicates.custom(context -> {
            CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
            PermissionSet permissions = source != null
                    ? source.permissions()
                    : LevelBasedPermissionSet.forLevel(context.permissionLevel());

            UUID playerUuid = context.type() == PermissionContext.Type.PLAYER
                    ? context.uuid()
                    : null;

            return check.test(playerUuid, permissions);
        }, false);
    }
}

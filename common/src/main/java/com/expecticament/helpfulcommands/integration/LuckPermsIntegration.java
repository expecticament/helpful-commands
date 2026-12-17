package com.expecticament.helpfulcommands.integration;

import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.platform.Services;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public final class LuckPermsIntegration {
    private static final boolean ENABLED =
            Services.PLATFORM.isModLoaded("luckperms")
                    && Services.PLATFORM.getEnvironmentType() == EnvironmentType.DEDICATED;

    private LuckPermsIntegration() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static boolean isEnabled() {
        return ENABLED;
    }

    public static boolean hasPermission(@NotNull UUID uuid, @NotNull Identifier id) {
        User user = LuckPermsProvider.get().getUserManager().getUser(uuid);
        if (user == null) {
            return false;
        }

        return user.getCachedData()
                .getPermissionData()
                .checkPermission(id.getNamespace() + "." + id.getPath().replace('/', '.'))
                .asBoolean();
    }
}

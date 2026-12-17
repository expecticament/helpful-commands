package com.expecticament.helpfulcommands.permission;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.integration.LuckPermsIntegration;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import org.jetbrains.annotations.NotNull;

public final class HcPermissions {
    private HcPermissions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    // TODO: NeoForge - https://github.com/neoforged/NeoForge/pull/3818

    public static @NotNull PermissionCheck require(@NotNull String path, @NotNull PermissionLevel vanillaLevel) {
        return require(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path), vanillaLevel);
    }

    public static @NotNull PermissionCheck require(@NotNull Identifier id, @NotNull PermissionLevel vanillaLevel) {
        if (LuckPermsIntegration.isEnabled()) {
            return new PermissionCheck.Require(Permission.Atom.create(id));
        }

        if (vanillaLevel == PermissionLevel.ALL) {
            return PermissionCheck.AlwaysPass.INSTANCE;
        }

        return new PermissionCheck.Require(new Permission.HasCommandLevel(vanillaLevel));
    }
}

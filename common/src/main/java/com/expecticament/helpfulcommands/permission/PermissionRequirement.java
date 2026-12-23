package com.expecticament.helpfulcommands.permission;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.integration.LuckPermsIntegration;
import com.expecticament.helpfulcommands.platform.Services;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Predicate;

public final class PermissionRequirement {
    private final Identifier id;
    private final PermissionLevel permissionLevel;
    private final Predicate<CommandSourceStack> predicate;

    public PermissionRequirement(@NotNull Identifier id, @NotNull PermissionLevel permissionLevel) {
        this.id = id;
        this.permissionLevel = permissionLevel;
        this.predicate = Services.PLATFORM.createCommandRequirement(this::check);
    }

    public PermissionRequirement(@NotNull String path, @NotNull PermissionLevel permissionLevel) {
        this(Identifier.fromNamespaceAndPath(Constants.MOD_ID, path), permissionLevel);
    }

    public @NotNull Identifier getId() {
        return id;
    }

    public @NotNull PermissionLevel getPermissionLevel() {
        return permissionLevel;
    }

    public boolean check(@Nullable UUID playerUuid, @NotNull PermissionSet permissions) {
        if (playerUuid != null && LuckPermsIntegration.isEnabled()) {
            return LuckPermsIntegration.hasPermission(playerUuid, id);
        }

        return permissionLevel == PermissionLevel.ALL
                || permissions.hasPermission(new Permission.HasCommandLevel(permissionLevel));
    }

    public boolean check(@NotNull ServerPlayer player) {
        return check(player.getUUID(), player.permissions());
    }

    public boolean check(@NotNull CommandSourceStack source) {
        return predicate.test(source);
    }

    public @NotNull Predicate<CommandSourceStack> asPredicate() {
        return predicate;
    }
}

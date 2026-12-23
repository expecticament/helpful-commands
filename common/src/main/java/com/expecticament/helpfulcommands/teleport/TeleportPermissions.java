package com.expecticament.helpfulcommands.teleport;

import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import org.jetbrains.annotations.NotNull;

public final class TeleportPermissions {
    public static final PermissionRequirement RESPOND =
            new PermissionRequirement("teleport_request.respond", PermissionLevel.ALL);

    public static final PermissionRequirement TPA =
            new PermissionRequirement("command.tpa", PermissionLevel.GAMEMASTERS);

    public static final PermissionRequirement TPAHERE =
            new PermissionRequirement("command.tpahere", PermissionLevel.GAMEMASTERS);

    private TeleportPermissions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static boolean canSend(@NotNull ServerPlayer player, @NotNull TeleportRequestType type) {
        return switch (type) {
            case TPA -> TPA.check(player);
            case TPAHERE -> TPAHERE.check(player);
        };
    }

    public static boolean canRespond(@NotNull ServerPlayer player) {
        return RESPOND.check(player);
    }
}

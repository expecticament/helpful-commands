package com.expecticament.helpfulcommands.teleport;

import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;

public final class TeleportPermissions {
    public static final PermissionCheck RESPOND = HcPermissions.require(
            "teleport_request.respond",
            PermissionLevel.ALL
    );
    public static final PermissionCheck TPA = HcPermissions.require(
            "command.tpa",
            PermissionLevel.GAMEMASTERS
    );
    public static final PermissionCheck TPAHERE = HcPermissions.require(
            "command.tpahere",
            PermissionLevel.GAMEMASTERS
    );

    private TeleportPermissions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static boolean canSend(@NotNull PermissionSet permissions, @NotNull TeleportRequestType type) {
        return switch (type) {
            case TPA -> TPA.check(permissions);
            case TPAHERE -> TPAHERE.check(permissions);
        };
    }

    public static boolean canRespond(@NotNull PermissionSet permissions) {
        return RESPOND.check(permissions);
    }
}

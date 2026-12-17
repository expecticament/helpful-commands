package com.expecticament.helpfulcommands.warp;

import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;

public final class WarpPermissions {
    public static final PermissionCheck WARP = HcPermissions.require(
            "command.warp",
            PermissionLevel.ALL
    );
    public static final PermissionCheck WARP_OTHERS = HcPermissions.require(
            "command.warp.others",
            PermissionLevel.GAMEMASTERS
    );
    public static final PermissionCheck WARPS = HcPermissions.require(
            "command.warps",
            PermissionLevel.ALL
    );
    public static final PermissionCheck WARPS_ADD = HcPermissions.require(
            "command.warps.add",
            PermissionLevel.ADMINS
    );
    public static final PermissionCheck WARPS_EDIT = HcPermissions.require(
            "command.warps.edit",
            PermissionLevel.ADMINS
    );
    public static final PermissionCheck WARPS_REMOVE = HcPermissions.require(
            "command.warps.remove",
            PermissionLevel.ADMINS
    );

    private WarpPermissions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    private static boolean canAccess(@NotNull PermissionSet permissions, @NotNull HcWarp warp) {
        return !warp.isRestricted()
                || HcPermissions.require(warp.getPermissionId(), PermissionLevel.GAMEMASTERS).check(permissions);
    }

    public static boolean canTeleport(@NotNull PermissionSet permissions, @NotNull HcWarp warp) {
        return WARP.check(permissions) && canAccess(permissions, warp);
    }

    public static boolean canViewInfo(@NotNull PermissionSet permissions, @NotNull HcWarp warp) {
        return WARPS.check(permissions) && (WARPS_EDIT.check(permissions) || canAccess(permissions, warp));
    }
}

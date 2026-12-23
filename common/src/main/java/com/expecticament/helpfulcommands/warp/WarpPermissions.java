package com.expecticament.helpfulcommands.warp;

import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.PermissionLevel;
import org.jetbrains.annotations.NotNull;

public final class WarpPermissions {
    public static final PermissionRequirement WARP =
            new PermissionRequirement("command.warp", PermissionLevel.ALL);

    public static final PermissionRequirement WARP_OTHERS =
            new PermissionRequirement("command.warp.others", PermissionLevel.GAMEMASTERS);

    public static final PermissionRequirement WARPS =
            new PermissionRequirement("command.warps", PermissionLevel.ALL);

    public static final PermissionRequirement WARPS_ADD =
            new PermissionRequirement("command.warps.add", PermissionLevel.ADMINS);

    public static final PermissionRequirement WARPS_EDIT =
            new PermissionRequirement("command.warps.edit", PermissionLevel.ADMINS);

    public static final PermissionRequirement WARPS_REMOVE =
            new PermissionRequirement("command.warps.remove", PermissionLevel.ADMINS);

    private WarpPermissions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    private static boolean canAccess(@NotNull CommandSourceStack source, @NotNull HcWarp warp) {
        return !warp.isRestricted()
                || new PermissionRequirement(warp.getPermissionId(), PermissionLevel.GAMEMASTERS).check(source);
    }

    public static boolean canTeleport(@NotNull CommandSourceStack source, @NotNull HcWarp warp) {
        return WARP.check(source) && canAccess(source, warp);
    }

    public static boolean canViewInfo(@NotNull CommandSourceStack source, @NotNull HcWarp warp) {
        return WARPS.check(source) && (WARPS_EDIT.check(source) || canAccess(source, warp));
    }
}

package com.expecticament.helpfulcommands.command.abilities;

import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.player.Abilities;
import org.jetbrains.annotations.NotNull;

public final class FlyCommand extends ToggleAbilityCommand {
    private static final PermissionCheck FLY = HcPermissions.require("command.fly", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck FLY_OTHERS = HcPermissions.require(
            "command.fly.others",
            PermissionLevel.GAMEMASTERS
    );

    public FlyCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, FLY, FLY_OTHERS);
    }

    @Override
    protected boolean isEnabled(@NotNull ServerPlayer player) {
        return player.getAbilities().mayfly;
    }

    @Override
    protected boolean apply(@NotNull ServerPlayer player, boolean enabled) {
        Abilities abilities = player.getAbilities();
        if (abilities.mayfly == enabled) {
            return false;
        }

        abilities.mayfly = enabled;
        if (!enabled) {
            abilities.flying = false;
        }

        player.onUpdateAbilities();

        return true;
    }
}

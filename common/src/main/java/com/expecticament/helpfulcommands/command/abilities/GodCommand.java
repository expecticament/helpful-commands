package com.expecticament.helpfulcommands.command.abilities;

import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.player.Abilities;
import org.jetbrains.annotations.NotNull;

public final class GodCommand extends ToggleAbilityCommand {
    private static final PermissionRequirement GOD =
            new PermissionRequirement("command.god", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement GOD_OTHERS =
            new PermissionRequirement("command.god.others", PermissionLevel.GAMEMASTERS);

    public GodCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, GOD, GOD_OTHERS);
    }

    @Override
    protected boolean isEnabled(@NotNull ServerPlayer player) {
        return player.getAbilities().invulnerable;
    }

    @Override
    protected boolean apply(@NotNull ServerPlayer player, boolean enabled) {
        Abilities abilities = player.getAbilities();
        if (abilities.invulnerable == enabled) {
            return false;
        }

        abilities.invulnerable = enabled;

        player.onUpdateAbilities();

        return true;
    }
}

package com.expecticament.helpfulcommands.permission;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;

public final class ModulePermissionCheck implements PermissionCheck {
    private final String moduleId;
    private final PermissionCheck permissionCheck;

    public static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "module");

    public static final MapCodec<ModulePermissionCheck> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.fieldOf("module")
                            .forGetter(ModulePermissionCheck::getModuleId),
                    PermissionCheck.CODEC.fieldOf("permission")
                            .forGetter(ModulePermissionCheck::getPermissionCheck)
            ).apply(instance, ModulePermissionCheck::new));

    public ModulePermissionCheck(@NotNull String moduleId, @NotNull PermissionCheck permissionCheck) {
        this.moduleId = moduleId;
        this.permissionCheck = permissionCheck;
    }

    public @NotNull String getModuleId() {
        return moduleId;
    }

    public @NotNull PermissionCheck getPermissionCheck() {
        return permissionCheck;
    }

    @Override
    public boolean check(@NotNull PermissionSet permissions) {
        return HelpfulCommands.api().getModuleManager().isModuleEnabled(moduleId) && permissionCheck.check(permissions);
    }

    @Override
    public @NotNull MapCodec<? extends PermissionCheck> codec() {
        return MAP_CODEC;
    }
}

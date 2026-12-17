package com.expecticament.helpfulcommands.api.warp;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Objects;

public final class HcWarp {
    private final String name;
    private final String description;
    private final HcLocation location;
    private final boolean restricted;

    public HcWarp(
            @NotNull String name,
            @NotNull String description,
            @NotNull HcLocation location,
            boolean restricted
    ) {
        this.name = ValidationRules.requireValidName(name);
        this.description = description.isBlank() ? "" : description;
        this.location = Objects.requireNonNull(location, "location must not be null");
        this.restricted = restricted;
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull String getDescription() {
        return description;
    }

    public @NotNull HcLocation getLocation() {
        return location;
    }

    public boolean isRestricted() {
        return restricted;
    }

    public @NotNull Identifier getPermissionId() {
        return Identifier.fromNamespaceAndPath(HelpfulCommandsAPI.MOD_ID, "warp." + name.toLowerCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return name;
    }
}

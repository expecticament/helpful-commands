package com.expecticament.helpfulcommands.api.home;

import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class HcHome {
    private final String name;
    private final HcLocation location;

    public HcHome(
            @NotNull String name,
            @NotNull HcLocation location
    ) {
        this.name = ValidationRules.requireValidName(name);
        this.location = Objects.requireNonNull(location, "location must not be null");
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull HcLocation getLocation() {
        return location;
    }

    @Override
    public String toString() {
        return name;
    }
}

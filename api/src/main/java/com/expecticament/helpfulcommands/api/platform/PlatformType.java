package com.expecticament.helpfulcommands.api.platform;

import org.jetbrains.annotations.NotNull;

public enum PlatformType {
    FABRIC("Fabric"),
    NEO_FORGE("NeoForge");

    private final String displayName;

    PlatformType(String displayName) {
        this.displayName = displayName;
    }

    public @NotNull String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}

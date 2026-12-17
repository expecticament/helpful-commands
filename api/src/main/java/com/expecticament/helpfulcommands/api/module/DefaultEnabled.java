package com.expecticament.helpfulcommands.api.module;

import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import org.jetbrains.annotations.NotNull;

public final class DefaultEnabled {
    private final boolean integrated;
    private final boolean dedicated;

    private DefaultEnabled(
            boolean integrated,
            boolean dedicated
    ) {
        this.integrated = integrated;
        this.dedicated = dedicated;
    }

    public static DefaultEnabled both() {
        return new DefaultEnabled(true, true);
    }

    public static DefaultEnabled neither() {
        return new DefaultEnabled(false, false);
    }

    public static DefaultEnabled integratedOnly() {
        return new DefaultEnabled(true, false);
    }

    public static DefaultEnabled dedicatedOnly() {
        return new DefaultEnabled(false, true);
    }

    public boolean forType(@NotNull EnvironmentType type) {
        return switch (type) {
            case INTEGRATED -> integrated;
            case DEDICATED -> dedicated;
        };
    }
}
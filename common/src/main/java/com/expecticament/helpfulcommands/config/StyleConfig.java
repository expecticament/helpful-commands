package com.expecticament.helpfulcommands.config;

import com.expecticament.helpfulcommands.api.style.HcStyle;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class StyleConfig {
    private String active = HcStyle.DEFAULT.getId().toString();

    public @NotNull Identifier getActive() {
        return Identifier.parse(active);
    }

    public void setActive(@NotNull Identifier id) {
        this.active = id.toString();
    }

    void validate() {
        Identifier.parse(Objects.requireNonNull(active, "active must not be null"));
    }
}

package com.expecticament.helpfulcommands.api.module;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class HcModule {
    public static final HcModule FUN = new HcModule("fun", "🎉", DefaultEnabled.both());
    public static final HcModule DANGEROUS = new HcModule("dangerous", "💥", DefaultEnabled.neither());

    private final String id;
    private final String icon;
    private final DefaultEnabled defaultEnabled;
    private final String nameTranslationKey;
    private final String descriptionTranslationKey;

    private HcModule(
            @NotNull String id,
            @NotNull String icon,
            @NotNull DefaultEnabled defaultEnabled
    ) {
        this.id = ValidationRules.requireValidId(id);
        if (icon.isBlank()) {
            throw new IllegalArgumentException("Module icon must not be blank");
        }
        this.icon = icon;
        this.defaultEnabled = Objects.requireNonNull(defaultEnabled, "defaultEnabled must not be null");
        this.nameTranslationKey = HelpfulCommandsAPI.MOD_ID + ".module." + id;
        this.descriptionTranslationKey = HelpfulCommandsAPI.MOD_ID + ".module." + id + ".description";
    }

    public @NotNull String getId() {
        return id;
    }

    public @NotNull String getIcon() {
        return icon;
    }

    public boolean isEnabledByDefault(@NotNull EnvironmentType environmentType) {
        return defaultEnabled.forType(environmentType);
    }

    public @NotNull String getNameTranslationKey() {
        return nameTranslationKey;
    }

    public @NotNull String getDescriptionTranslationKey() {
        return descriptionTranslationKey;
    }

    @Override
    public String toString() {
        return id;
    }
}

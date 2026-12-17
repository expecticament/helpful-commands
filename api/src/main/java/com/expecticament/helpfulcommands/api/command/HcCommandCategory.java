package com.expecticament.helpfulcommands.api.command;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import org.jetbrains.annotations.NotNull;

public final class HcCommandCategory {
    public static final HcCommandCategory GENERAL = new HcCommandCategory("general");
    public static final HcCommandCategory ABILITIES = new HcCommandCategory("abilities");
    public static final HcCommandCategory INVENTORY = new HcCommandCategory("inventory");
    public static final HcCommandCategory TELEPORTATION = new HcCommandCategory("teleportation");
    public static final HcCommandCategory ENTITIES = new HcCommandCategory("entities");
    public static final HcCommandCategory WORLD = new HcCommandCategory("world");
    public static final HcCommandCategory FUN = new HcCommandCategory("fun");

    private final String id;
    private final String nameTranslationKey;
    private final String descriptionTranslationKey;

    private HcCommandCategory(@NotNull String id) {
        this.id = ValidationRules.requireValidId(id);
        this.nameTranslationKey = HelpfulCommandsAPI.MOD_ID + ".command_category." + id;
        this.descriptionTranslationKey = HelpfulCommandsAPI.MOD_ID + ".command_category." + id + ".description";
    }

    public @NotNull String getId() {
        return id;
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

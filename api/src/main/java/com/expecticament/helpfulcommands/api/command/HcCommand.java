package com.expecticament.helpfulcommands.api.command;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class HcCommand {
    public static final HcCommand HELPFULCOMMANDS = new HcCommand(HelpfulCommandsAPI.MOD_ID, HcCommandCategory.GENERAL);

    public static final HcCommand FLY = new HcCommand("fly", HcCommandCategory.ABILITIES);
    public static final HcCommand GOD = new HcCommand("god", HcCommandCategory.ABILITIES);
    public static final HcCommand SPEED = new HcCommand("speed", HcCommandCategory.ABILITIES);
    public static final HcCommand REACH = new HcCommand("reach", HcCommandCategory.ABILITIES);

    public static final HcCommand DISENCHANT = new HcCommand("disenchant", HcCommandCategory.INVENTORY);
    public static final HcCommand ECHEST = new HcCommand("echest", HcCommandCategory.INVENTORY);
    public static final HcCommand HAT = new HcCommand("hat", HcCommandCategory.INVENTORY);
    public static final HcCommand INVSEE = new HcCommand("invsee", HcCommandCategory.INVENTORY);
    public static final HcCommand MORE = new HcCommand("more", HcCommandCategory.INVENTORY);
    public static final HcCommand RENAME = new HcCommand("rename", HcCommandCategory.INVENTORY);
    public static final HcCommand REPAIR = new HcCommand("repair", HcCommandCategory.INVENTORY);
    public static final HcCommand SMELT = new HcCommand("smelt", HcCommandCategory.INVENTORY);

    public static final HcCommand DEATHPOS = new HcCommand("deathpos", HcCommandCategory.TELEPORTATION);
    public static final HcCommand DIMENSION = new HcCommand("dimension", HcCommandCategory.TELEPORTATION);
    public static final HcCommand HOME = new HcCommand("home", HcCommandCategory.TELEPORTATION);
    public static final HcCommand HOMES = new HcCommand("homes", HcCommandCategory.TELEPORTATION);
    public static final HcCommand JUMP = new HcCommand("jump", HcCommandCategory.TELEPORTATION);
    public static final HcCommand SPAWN = new HcCommand("spawn", HcCommandCategory.TELEPORTATION);
    public static final HcCommand TPA = new HcCommand("tpa", HcCommandCategory.TELEPORTATION);
    public static final HcCommand TPAHERE = new HcCommand("tpahere", HcCommandCategory.TELEPORTATION);
    public static final HcCommand TPACCEPT = new HcCommand("tpaccept", HcCommandCategory.TELEPORTATION);
    public static final HcCommand TPDENY = new HcCommand("tpdeny", HcCommandCategory.TELEPORTATION);
    public static final HcCommand TPCANCEL = new HcCommand("tpcancel", HcCommandCategory.TELEPORTATION);
    public static final HcCommand WARP = new HcCommand("warp", HcCommandCategory.TELEPORTATION);
    public static final HcCommand WARPS = new HcCommand("warps", HcCommandCategory.TELEPORTATION);

    public static final HcCommand COORDS = new HcCommand("coords", HcCommandCategory.ENTITIES);
    public static final HcCommand DMG = new HcCommand("dmg", HcCommandCategory.ENTITIES);
    public static final HcCommand EXTINGUISH = new HcCommand("extinguish", HcCommandCategory.ENTITIES);
    public static final HcCommand FEED = new HcCommand("feed", HcCommandCategory.ENTITIES);
    public static final HcCommand GM = new HcCommand("gm", HcCommandCategory.ENTITIES);
    public static final HcCommand HEAL = new HcCommand("heal", HcCommandCategory.ENTITIES);
    public static final HcCommand IGNITE = new HcCommand("ignite", HcCommandCategory.ENTITIES);
    public static final HcCommand NEAR = new HcCommand("near", HcCommandCategory.ENTITIES);

    public static final HcCommand KILLITEMS = new HcCommand("killitems", HcCommandCategory.WORLD);
    public static final HcCommand DAY = new HcCommand("day", HcCommandCategory.WORLD);
    public static final HcCommand NIGHT = new HcCommand("night", HcCommandCategory.WORLD);
    public static final HcCommand EXPLOSION = new HcCommand("explosion", HcCommandCategory.WORLD, HcModule.DANGEROUS);
    public static final HcCommand FIREBALL = new HcCommand("fireball", HcCommandCategory.WORLD, HcModule.DANGEROUS);
    public static final HcCommand LIGHTNING = new HcCommand("lightning", HcCommandCategory.WORLD);

    public static final HcCommand COINFLIP = new HcCommand("coinflip", HcCommandCategory.FUN, HcModule.FUN);

    private final String name;
    private final HcCommandCategory category;
    private final @Nullable HcModule module;
    private final String descriptionTranslationKey;

    private HcCommand(
            @NotNull String name,
            @NotNull HcCommandCategory category
    ) {
        this(name, category, null);
    }

    private HcCommand(
            @NotNull String name,
            @NotNull HcCommandCategory category,
            @Nullable HcModule module
    ) {
        this.name = ValidationRules.requireValidCommandName(name);
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.module = module;
        this.descriptionTranslationKey = HelpfulCommandsAPI.MOD_ID + ".commands." + name + ".description";
    }

    public @NotNull String getName() {
        return name;
    }

    public @NotNull HcCommandCategory getCategory() {
        return category;
    }

    public @Nullable HcModule getModule() {
        return module;
    }

    public @NotNull String getDescriptionTranslationKey() {
        return descriptionTranslationKey;
    }

    @Override
    public String toString() {
        return name;
    }
}

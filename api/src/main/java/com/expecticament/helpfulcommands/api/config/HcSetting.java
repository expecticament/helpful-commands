package com.expecticament.helpfulcommands.api.config;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class HcSetting<T> {
    public static final HcSetting<Boolean> DISPLAY_PLAYER_HEADS =
            bool("display_player_heads", true, false);
    public static final HcSetting<Double> SPEED_MULTIPLIER_LIMIT =
            decimal("speed_multiplier_limit", 32, 1, 1024, true);
    public static final HcSetting<Double> REACH_RANGE_LIMIT =
            decimal("reach_range_limit", 64, 1, 64, true);
    public static final HcSetting<Integer> MORE_AMOUNT_LIMIT =
            integer("more_amount_limit", 63, 1, 2304, true);
    public static final HcSetting<Integer> HOME_LIMIT =
            integer("home_limit", 5, 1, Integer.MAX_VALUE, true);
    public static final HcSetting<Integer> HOME_TELEPORT_COOLDOWN =
            integer("home_teleport_cooldown", 0, 0, Integer.MAX_VALUE, true);
    public static final HcSetting<Integer> TELEPORT_REQUEST_TIMEOUT =
            integer("teleport_request_timeout", 60, 1, Integer.MAX_VALUE, false);
    public static final HcSetting<Integer> TELEPORT_REQUEST_COOLDOWN =
            integer("teleport_request_cooldown", 0, 0, Integer.MAX_VALUE, true);
    public static final HcSetting<Double> JUMP_DISTANCE_LIMIT =
            decimal("jump_distance_limit", 2048, 1, 16384, true);
    public static final HcSetting<Integer> NEAR_RANGE_LIMIT =
            integer("near_range_limit", 256, 1, 16384, true);
    public static final HcSetting<Integer> KILLITEMS_RANGE_LIMIT =
            integer("killitems_range_limit", 256, 1, 16384, true);
    public static final HcSetting<Integer> EXPLOSION_POWER_LIMIT =
            integer("explosion_power_limit", 5, 1, 100, true);
    public static final HcSetting<Integer> FIREBALL_POWER_LIMIT =
            integer("fireball_power_limit", 5, 1, 100, true);

    private final String id;
    private final SettingType<T> type;
    private final T defaultValue;
    private final boolean supportsOverrides;
    private final String descriptionTranslationKey;

    private HcSetting(
            @NotNull String id,
            @NotNull SettingType<T> type,
            @NotNull T defaultValue,
            boolean supportsOverrides
    ) {
        this.id = ValidationRules.requireValidId(id);
        this.type = Objects.requireNonNull(type, "type must not be null");
        type.validate(defaultValue);
        this.defaultValue = defaultValue;
        this.supportsOverrides = supportsOverrides;
        this.descriptionTranslationKey = HelpfulCommandsAPI.MOD_ID + ".setting." + id + ".description";
    }

    private static @NotNull HcSetting<Boolean> bool(
            @NotNull String id,
            boolean defaultValue,
            boolean supportsOverrides
    ) {
        return new HcSetting<>(id, new SettingType.BooleanType(), defaultValue, supportsOverrides);
    }

    private static @NotNull HcSetting<Integer> integer(
            @NotNull String id,
            int defaultValue,
            int min,
            int max,
            boolean supportsOverrides
    ) {
        return new HcSetting<>(id, new SettingType.IntegerType(min, max), defaultValue, supportsOverrides);
    }

    private static @NotNull HcSetting<Double> decimal(
            @NotNull String id,
            double defaultValue,
            double min,
            double max,
            boolean supportsOverrides
    ) {
        return new HcSetting<>(id, new SettingType.DoubleType(min, max), defaultValue, supportsOverrides);
    }

    private static @NotNull HcSetting<String> string(
            @NotNull String id,
            @NotNull String defaultValue,
            boolean supportsOverrides
    ) {
        return new HcSetting<>(id, new SettingType.StringType(), defaultValue, supportsOverrides);
    }

    private static <E extends Enum<E>> @NotNull HcSetting<E> enumeration(
            @NotNull String id,
            @NotNull E defaultValue,
            boolean supportsOverrides
    ) {
        return new HcSetting<>(
                id,
                new SettingType.EnumType<>(defaultValue.getDeclaringClass()),
                defaultValue,
                supportsOverrides
        );
    }

    public @NotNull String getId() {
        return id;
    }

    public @NotNull SettingType<T> getType() {
        return type;
    }

    public @NotNull T getDefaultValue() {
        return defaultValue;
    }

    public boolean supportsOverrides() {
        return supportsOverrides;
    }

    public @NotNull String getDescriptionTranslationKey() {
        return descriptionTranslationKey;
    }
}

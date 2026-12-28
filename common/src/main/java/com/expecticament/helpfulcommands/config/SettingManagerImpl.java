package com.expecticament.helpfulcommands.config;

import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.config.SettingManager;
import com.expecticament.helpfulcommands.api.config.error.SettingError;
import com.expecticament.helpfulcommands.api.util.Result;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SettingManagerImpl implements SettingManager {
    private final Map<String, HcSetting<?>> settings = new LinkedHashMap<>();

    public SettingManagerImpl() {
        registerSetting(HcSetting.DISPLAY_PLAYER_HEADS);
        registerSetting(HcSetting.SPEED_MULTIPLIER_LIMIT);
        registerSetting(HcSetting.REACH_RANGE_LIMIT);
        registerSetting(HcSetting.MORE_AMOUNT_LIMIT);
        registerSetting(HcSetting.HOME_LIMIT);
        registerSetting(HcSetting.HOME_TELEPORT_COOLDOWN);
        registerSetting(HcSetting.TELEPORT_REQUEST_TIMEOUT);
        registerSetting(HcSetting.TELEPORT_REQUEST_COOLDOWN);
        registerSetting(HcSetting.JUMP_DISTANCE_LIMIT);
        registerSetting(HcSetting.NEAR_RANGE_LIMIT);
        registerSetting(HcSetting.KILLITEMS_RANGE_LIMIT);
        registerSetting(HcSetting.EXPLOSION_POWER_LIMIT);
        registerSetting(HcSetting.FIREBALL_POWER_LIMIT);
    }

    @Override
    public @NotNull List<HcSetting<?>> getSettings() {
        return List.copyOf(settings.values());
    }

    @Override
    public @Nullable HcSetting<?> getSetting(@NotNull String id) {
        return settings.get(id);
    }

    @Override
    public <T> @NotNull Result<T, SettingError> getValue(@NotNull HcSetting<T> setting) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(SettingError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        String id = setting.getId();
        Object value = ConfigStore.read().getSettings().get(id);
        if (value == null) {
            return Result.failure(SettingError.NOT_FOUND, "Setting not found: " + id);
        }

        return Result.success(setting.getType().getValueClass().cast(value));
    }

    @Override
    public <T> @NotNull Result<T, SettingError> getValue(@NotNull HcSetting<T> setting, @NotNull UUID playerUuid) {
        // TODO: LuckPerms metadata overrides
        return getValue(setting);
    }

    @Override
    public <T> @NotNull Result<T, SettingError> setValue(@NotNull HcSetting<T> setting, @NotNull T value) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(SettingError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        String id = setting.getId();
        Map<String, Object> settings = ConfigStore.read().getSettings();
        Object currentValue = settings.get(id);
        if (currentValue == null) {
            return Result.failure(SettingError.NOT_FOUND, "Setting not found: " + id);
        }

        try {
            setting.getType().validate(value);
        } catch (IllegalArgumentException e) {
            return Result.failure(SettingError.INVALID_VALUE, e.getMessage());
        }

        if (!currentValue.equals(value)) {
            settings.put(id, value);
            ConfigStore.markDirty();
        }

        return Result.success(value);
    }

    private void registerSetting(@NotNull HcSetting<?> setting) {
        String id = setting.getId();
        if (settings.putIfAbsent(id, setting) != null) {
            throw new IllegalStateException("Setting is already registered: " + id);
        }
    }
}

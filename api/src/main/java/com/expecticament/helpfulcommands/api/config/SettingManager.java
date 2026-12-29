package com.expecticament.helpfulcommands.api.config;

import com.expecticament.helpfulcommands.api.config.error.SettingError;
import com.expecticament.helpfulcommands.api.util.Result;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public interface SettingManager {
    @NotNull List<HcSetting<?>> getSettings();

    @Nullable HcSetting<?> getSetting(@NotNull String id);

    <T> @NotNull Result<T, SettingError> getValue(@NotNull HcSetting<T> setting);

    <T> @NotNull Result<T, SettingError> getValue(
            @NotNull HcSetting<T> setting,
            @NotNull UUID playerUuid
    );

    default <T> @NotNull T getValueOrDefault(@NotNull HcSetting<T> setting) {
        Result<T, SettingError> result = getValue(setting);
        return result.isSuccess() ? result.getValue() : setting.getDefaultValue();
    }

    default <T> @NotNull T getValueOrDefault(
            @NotNull HcSetting<T> setting,
            @NotNull UUID playerUuid
    ) {
        Result<T, SettingError> result = getValue(setting, playerUuid);
        return result.isSuccess() ? result.getValue() : setting.getDefaultValue();
    }

    <T> @NotNull Result<T, SettingError> setValue(
            @NotNull HcSetting<T> setting,
            @NotNull T value
    );

    default <T> @NotNull Result<T, SettingError> resetValue(@NotNull HcSetting<T> setting) {
        return setValue(setting, setting.getDefaultValue());
    }
}

package com.expecticament.helpfulcommands.config;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.config.SettingType;
import com.google.gson.*;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class SettingsAdapter
        implements JsonSerializer<Map<String, Object>>, JsonDeserializer<Map<String, Object>> {
    private SettingsAdapter() {
        // Don't throw (GSON instantiates it)
    }

    @Override
    public @NotNull JsonElement serialize(
            @NotNull Map<String, Object> settings,
            @NotNull Type type,
            @NotNull JsonSerializationContext context
    ) {
        JsonObject json = new JsonObject();

        settings.forEach((id, value) -> json.add(id, serializeValue(value)));

        return json;
    }

    @Override
    public @NotNull Map<String, Object> deserialize(
            @NotNull JsonElement json,
            @NotNull Type type,
            @NotNull JsonDeserializationContext context
    ) throws JsonParseException {
        Map<String, Object> settings = new LinkedHashMap<>();

        if (!json.isJsonObject()) {
            throw new JsonParseException("Expected settings to be a JSON object");
        }

        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
            String id = entry.getKey();
            HcSetting<?> setting = HelpfulCommands.api().getSettingManager().getSetting(id);

            if (setting == null) {
                Constants.LOGGER.warn("Ignoring unknown setting: {}", id);
                continue;
            }

            try {
                settings.put(id, deserializeValue(setting, entry.getValue()));
            } catch (RuntimeException e) {
                throw new JsonParseException("Invalid setting: " + id, e);
            }
        }

        return settings;
    }

    private static @NotNull JsonElement serializeValue(@NotNull Object value) {
        return switch (value) {
            case Integer number -> new JsonPrimitive(number);
            case Double number -> new JsonPrimitive(number);
            case Boolean bool -> new JsonPrimitive(bool);
            case String string -> new JsonPrimitive(string);
            case Enum<?> constant -> new JsonPrimitive(constant.name().toLowerCase(Locale.ROOT));
            default -> throw new IllegalArgumentException("Unsupported setting value: " + value);
        };
    }

    private static <T> @NotNull T deserializeValue(@NotNull HcSetting<T> setting, @NotNull JsonElement element) {
        if (!(element instanceof JsonPrimitive primitive)) {
            throw new IllegalArgumentException("Expected a JSON primitive");
        }

        SettingType<T> type = setting.getType();
        Object value = switch (type) {
            case SettingType.BooleanType _ -> {
                if (!primitive.isBoolean()) {
                    throw new IllegalArgumentException("Expected a boolean");
                }

                yield primitive.getAsBoolean();
            }
            case SettingType.IntegerType _ -> {
                if (!primitive.isNumber()) {
                    throw new IllegalArgumentException("Expected an integer");
                }

                try {
                    yield primitive.getAsBigDecimal().intValueExact();
                } catch (ArithmeticException e) {
                    throw new IllegalArgumentException("Expected an integer", e);
                }
            }
            case SettingType.DoubleType _ -> {
                if (!primitive.isNumber()) {
                    throw new IllegalArgumentException("Expected a number");
                }

                yield primitive.getAsDouble();
            }
            case SettingType.StringType _ -> readString(primitive);
            case SettingType.EnumType<?> enumType -> {
                String name = readString(primitive);
                yield Arrays.stream(enumType.enumClass().getEnumConstants())
                        .filter(constant -> constant.name().equalsIgnoreCase(name))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unknown enum value: " + name));
            }
        };

        T result = type.getValueClass().cast(value);
        type.validate(result);

        return result;
    }

    private static @NotNull String readString(@NotNull JsonPrimitive primitive) {
        if (!primitive.isString()) {
            throw new IllegalArgumentException("Expected a string");
        }

        return primitive.getAsString();
    }
}

package com.expecticament.helpfulcommands.config;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.api.platform.EnvironmentType;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import com.expecticament.helpfulcommands.io.JsonIO;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class ConfigStore {
    private static final String FILE_NAME = "config";
    private static JsonIO<Config> io;

    private ConfigStore() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static final class Config {
        private Map<String, Boolean> modules = new LinkedHashMap<>();
        private StyleConfig style = new StyleConfig();

        public @NotNull Map<String, Boolean> getModules() {
            return modules;
        }

        public @NotNull StyleConfig getStyle() {
            return style;
        }
    }

    public static boolean isInitialized() {
        return io != null;
    }

    public static void initialize() {
        io = new JsonIO<>(HelpfulCommands.getServerWorldPath().resolve("config"), FILE_NAME, Config.class);

        Config data = io.getData();

        if (data == null) {
            data = new Config();
            io.setData(data);
        } else {
            validate(data);
        }

        EnvironmentType environmentType = HelpfulCommands.api().getPlatform().getEnvironmentType();

        for (HcModule module : HelpfulCommands.api().getModuleManager().getModules()) {
            if (data.modules.putIfAbsent(module.getId(), module.isEnabledByDefault(environmentType)) == null) {
                io.markDirty();
            }
        }
    }

    private static void validate(@NotNull Config data) {
        Objects.requireNonNull(data.modules, "modules must not be null");
        Objects.requireNonNull(data.style, "style must not be null");

        for (Map.Entry<String, Boolean> entry : data.modules.entrySet()) {
            ValidationRules.requireValidId(entry.getKey());
            Objects.requireNonNull(entry.getValue(), "Missing enabled state for module '" + entry.getKey() + "'");
        }

        data.style.validate();
    }

    public static @NotNull Config read() {
        return Objects.requireNonNull(io.getData(), "Config data is not initialized");
    }

    public static void markDirty() {
        io.markDirty();
    }

    public static void flush() {
        if (io != null) {
            io.flush();
        }
    }

    public static void shutdown() {
        io = null;
    }
}

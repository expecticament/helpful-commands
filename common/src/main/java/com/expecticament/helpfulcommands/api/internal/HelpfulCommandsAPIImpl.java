package com.expecticament.helpfulcommands.api.internal;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.command.CommandManager;
import com.expecticament.helpfulcommands.api.module.ModuleManager;
import com.expecticament.helpfulcommands.api.platform.Platform;
import com.expecticament.helpfulcommands.api.style.StyleManager;
import com.expecticament.helpfulcommands.api.warp.WarpManager;
import com.expecticament.helpfulcommands.command.CommandManagerImpl;
import com.expecticament.helpfulcommands.module.ModuleManagerImpl;
import com.expecticament.helpfulcommands.platform.PlatformImpl;
import com.expecticament.helpfulcommands.platform.Services;
import com.expecticament.helpfulcommands.style.StyleManagerImpl;
import com.expecticament.helpfulcommands.warp.WarpManagerImpl;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class HelpfulCommandsAPIImpl implements HelpfulCommandsAPI {
    private static final String API_VERSION = readApiVersion();

    private final Platform platform = new PlatformImpl();
    private final ModuleManager moduleManager = new ModuleManagerImpl();
    private final CommandManager commandManager = new CommandManagerImpl(moduleManager);
    private final StyleManager styleManager = new StyleManagerImpl();
    private final WarpManager warpManager = new WarpManagerImpl();

    @Override
    public @NotNull String getModVersion() {
        return Services.PLATFORM.getModVersion();
    }

    @Override
    public @NotNull String getApiVersion() {
        return API_VERSION;
    }

    @Override
    public @NotNull Platform getPlatform() {
        return platform;
    }

    @Override
    public @NotNull CommandManager getCommandManager() {
        return commandManager;
    }

    @Override
    public @NotNull ModuleManager getModuleManager() {
        return moduleManager;
    }

    @Override
    public @NotNull StyleManager getStyleManager() {
        return styleManager;
    }

    @Override
    public @NotNull WarpManager getWarpManager() {
        return warpManager;
    }

    private static @NotNull String readApiVersion() {
        try (InputStream stream = HelpfulCommandsAPI.class.getResourceAsStream("api.properties")) {
            if (stream == null) {
                Constants.LOGGER.warn("Could not find api.properties");
                return "unknown";
            }

            Properties properties = new Properties();
            properties.load(stream);

            String version = properties.getProperty("version");
            if (version == null || version.isBlank() || version.startsWith("${")) {
                Constants.LOGGER.warn("Invalid API version in api.properties");
                return "unknown";
            }

            return version;
        } catch (IOException e) {
            Constants.LOGGER.error("Failed to read api.properties", e);
            return "unknown";
        }
    }
}

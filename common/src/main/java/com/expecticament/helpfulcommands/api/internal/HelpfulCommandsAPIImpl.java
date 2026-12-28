package com.expecticament.helpfulcommands.api.internal;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.platform.Platform;
import com.expecticament.helpfulcommands.command.CommandManagerImpl;
import com.expecticament.helpfulcommands.config.SettingManagerImpl;
import com.expecticament.helpfulcommands.event.EventBusImpl;
import com.expecticament.helpfulcommands.home.HomeManagerImpl;
import com.expecticament.helpfulcommands.module.ModuleManagerImpl;
import com.expecticament.helpfulcommands.platform.Services;
import com.expecticament.helpfulcommands.style.StyleManagerImpl;
import com.expecticament.helpfulcommands.teleport.TeleportRequestManagerImpl;
import com.expecticament.helpfulcommands.warp.WarpManagerImpl;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class HelpfulCommandsAPIImpl implements HelpfulCommandsAPI {
    private static final String API_VERSION = readApiVersion();

    private final EventBusImpl eventBus = new EventBusImpl();

    private final ModuleManagerImpl moduleManager = new ModuleManagerImpl();
    private final CommandManagerImpl commandManager = new CommandManagerImpl(moduleManager);
    private final SettingManagerImpl settingManager = new SettingManagerImpl();
    private final StyleManagerImpl styleManager = new StyleManagerImpl();
    private final WarpManagerImpl warpManager = new WarpManagerImpl();
    private final HomeManagerImpl homeManager = new HomeManagerImpl();
    private final TeleportRequestManagerImpl teleportRequestManager = new TeleportRequestManagerImpl();

    @Override
    public @NotNull String getModVersion() {
        return Services.PLATFORM.getModVersion();
    }

    @Override
    public @NotNull String getApiVersion() {
        return API_VERSION;
    }

    @Override
    public @NotNull EventBusImpl getEventBus() {
        return eventBus;
    }

    @Override
    public @NotNull Platform getPlatform() {
        return Services.PLATFORM;
    }

    @Override
    public @NotNull CommandManagerImpl getCommandManager() {
        return commandManager;
    }

    @Override
    public @NotNull SettingManagerImpl getSettingManager() {
        return settingManager;
    }

    @Override
    public @NotNull ModuleManagerImpl getModuleManager() {
        return moduleManager;
    }

    @Override
    public @NotNull StyleManagerImpl getStyleManager() {
        return styleManager;
    }

    @Override
    public @NotNull WarpManagerImpl getWarpManager() {
        return warpManager;
    }

    @Override
    public @NotNull HomeManagerImpl getHomeManager() {
        return homeManager;
    }

    @Override
    public @NotNull TeleportRequestManagerImpl getTeleportRequestManager() {
        return teleportRequestManager;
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

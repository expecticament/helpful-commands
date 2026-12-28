package com.expecticament.helpfulcommands.api;

import com.expecticament.helpfulcommands.api.command.CommandManager;
import com.expecticament.helpfulcommands.api.config.SettingManager;
import com.expecticament.helpfulcommands.api.event.EventBus;
import com.expecticament.helpfulcommands.api.home.HomeManager;
import com.expecticament.helpfulcommands.api.module.ModuleManager;
import com.expecticament.helpfulcommands.api.platform.Platform;
import com.expecticament.helpfulcommands.api.style.StyleManager;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestManager;
import com.expecticament.helpfulcommands.api.warp.WarpManager;
import org.jetbrains.annotations.NotNull;

public interface HelpfulCommandsAPI {
    String MOD_ID = "helpfulcommands";

    @NotNull String getModVersion();

    @NotNull String getApiVersion();

    @NotNull EventBus getEventBus();

    @NotNull Platform getPlatform();

    @NotNull CommandManager getCommandManager();

    @NotNull SettingManager getSettingManager();

    @NotNull ModuleManager getModuleManager();

    @NotNull StyleManager getStyleManager();

    @NotNull WarpManager getWarpManager();

    @NotNull HomeManager getHomeManager();

    @NotNull TeleportRequestManager getTeleportRequestManager();
}

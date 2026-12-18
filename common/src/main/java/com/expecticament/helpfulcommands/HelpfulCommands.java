package com.expecticament.helpfulcommands;

import com.expecticament.helpfulcommands.api.internal.ApiRegistrationUtil;
import com.expecticament.helpfulcommands.api.internal.HelpfulCommandsAPIImpl;
import com.expecticament.helpfulcommands.api.style.HcStyle;
import com.expecticament.helpfulcommands.api.style.error.StyleSetError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.CommandManagerImpl;
import com.expecticament.helpfulcommands.config.ConfigStore;
import com.expecticament.helpfulcommands.module.ModuleManagerImpl;
import com.expecticament.helpfulcommands.platform.PlatformImpl;
import com.expecticament.helpfulcommands.style.StyleManagerImpl;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.player.PlayerDataStore;
import com.expecticament.helpfulcommands.warp.WarpManagerImpl;
import com.expecticament.helpfulcommands.warp.WarpsStore;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

public final class HelpfulCommands {
    private static PlatformImpl platform;
    private static ModuleManagerImpl moduleManager;
    private static CommandManagerImpl commandManager;
    private static StyleManagerImpl styleManager;
    private static WarpManagerImpl warpManager;

    private static MinecraftServer server;
    private static Path serverWorldPath;

    private HelpfulCommands() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static void init() {
        HelpfulCommandsAPIImpl apiImpl = new HelpfulCommandsAPIImpl();

        platform = (PlatformImpl) apiImpl.getPlatform();
        moduleManager = (ModuleManagerImpl) apiImpl.getModuleManager();
        commandManager = (CommandManagerImpl) apiImpl.getCommandManager();
        styleManager = (StyleManagerImpl) apiImpl.getStyleManager();
        warpManager = (WarpManagerImpl) apiImpl.getWarpManager();

        ApiRegistrationUtil.registerProvider(apiImpl);
    }

    public static void onServerStarting(MinecraftServer server) {
        HelpfulCommands.server = server;
        serverWorldPath = server.getWorldPath(LevelResource.ROOT).resolve(Constants.FOLDER_NAME).normalize();

        ConfigStore.initialize();
        WarpsStore.initialize();
        TranslationManager.initialize();

        Identifier configStyleId = ConfigStore.read().getStyle().getActive();
        Result<HcStyle, StyleSetError> result = styleManager.setActiveStyle(configStyleId);
        if (!result.isSuccess()) {
            if (result.getError() == StyleSetError.NOT_FOUND) {
                Constants.LOGGER.warn("Style '{}' was not found. Falling back to the default style.", configStyleId);
                styleManager.setActiveStyle(HcStyle.DEFAULT.getId());
            } else {
                throw new IllegalStateException(result.getMessage());
            }
        }
    }

    public static void onServerStopped(MinecraftServer server) {
        save(server);

        ConfigStore.shutdown();
        WarpsStore.shutdown();
        PlayerDataStore.shutdown();

        HelpfulCommands.server = null;
        serverWorldPath = null;
    }

    public static void save(MinecraftServer server) {
        trySave("config", ConfigStore::flush);
        trySave("warps", WarpsStore::flush);
        PlayerDataStore.flush();
    }

    public static void onPlayerJoin(@NotNull ServerPlayer player) {
        if (!PlayerDataStore.load(player.getUUID())) {
            player.sendSystemMessage(CommandFeedback.errorMessage(
                    player.createCommandSourceStack(),
                    Constants.MOD_ID + ".error.corrupted_player_data"
            ));
        }
    }

    public static void onPlayerLeave(@NotNull ServerPlayer player) {
        PlayerDataStore.unload(player.getUUID());
    }

    public static void onPlayerDeath(@NotNull ServerPlayer player) {
        PlayerDataStore.onDeath(player.getUUID());
    }

    public static void registerCommands(
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection selection
    ) {
        commandManager.registerCommands(dispatcher, buildContext, selection);
    }

    public static @NotNull PlatformImpl platform() {
        return platform;
    }

    public static @NotNull ModuleManagerImpl moduleManager() {
        return moduleManager;
    }

    public static @NotNull CommandManagerImpl commandManager() {
        return commandManager;
    }

    public static @NotNull StyleManagerImpl styleManager() {
        return styleManager;
    }

    public static @NotNull WarpManagerImpl warpManager() {
        return warpManager;
    }

    public static @NotNull MinecraftServer getServer() {
        if (server == null) {
            throw new IllegalStateException("Server is not available");
        }
        return server;
    }

    public static @NotNull Path getServerWorldPath() {
        if (serverWorldPath == null) {
            throw new IllegalStateException("Server world path is not available");
        }
        return serverWorldPath;
    }

    private static void trySave(@NotNull String name, @NotNull Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            Constants.LOGGER.error("Failed to save {}", name, e);
        }
    }
}

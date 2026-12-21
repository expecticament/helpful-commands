package com.expecticament.helpfulcommands;

import com.expecticament.helpfulcommands.api.event.EventBus;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestAcceptedEvent;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestCanceledEvent;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestDeniedEvent;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestSentEvent;
import com.expecticament.helpfulcommands.api.internal.ApiRegistrationUtil;
import com.expecticament.helpfulcommands.api.internal.HelpfulCommandsAPIImpl;
import com.expecticament.helpfulcommands.api.style.HcStyle;
import com.expecticament.helpfulcommands.api.style.error.StyleSetError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.config.ConfigStore;
import com.expecticament.helpfulcommands.teleport.TeleportRequestListener;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.player.PlayerDataStore;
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
import java.util.UUID;

public final class HelpfulCommands {
    private static HelpfulCommandsAPIImpl api;

    private static MinecraftServer server;
    private static Path serverWorldPath;

    private HelpfulCommands() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static void init() {
        api = new HelpfulCommandsAPIImpl();

        EventBus eventBus = api.getEventBus();
        eventBus.subscribe(TeleportRequestSentEvent.class, TeleportRequestListener::onSent);
        eventBus.subscribe(TeleportRequestAcceptedEvent.class, TeleportRequestListener::onAccepted);
        eventBus.subscribe(TeleportRequestDeniedEvent.class, TeleportRequestListener::onDenied);
        eventBus.subscribe(TeleportRequestCanceledEvent.class, TeleportRequestListener::onCanceled);

        ApiRegistrationUtil.registerProvider(api);
    }

    public static @NotNull HelpfulCommandsAPIImpl api() {
        if (api == null) {
            throw new IllegalStateException("API is not initialized");
        }

        return api;
    }

    public static void onServerStarting(@NotNull MinecraftServer server) {
        HelpfulCommands.server = server;
        serverWorldPath = server.getWorldPath(LevelResource.ROOT).resolve(Constants.FOLDER_NAME).normalize();

        ConfigStore.initialize();
        WarpsStore.initialize();
        PlayerDataStore.initialize();
        TranslationManager.initialize();

        Identifier configStyleId = ConfigStore.read().getStyle().getActive();
        Result<HcStyle, StyleSetError> result = api().getStyleManager().setActiveStyle(configStyleId);
        if (!result.isSuccess()) {
            if (result.getError() == StyleSetError.NOT_FOUND) {
                Constants.LOGGER.warn("Style '{}' was not found. Falling back to the default style.", configStyleId);
                api().getStyleManager().setActiveStyle(HcStyle.DEFAULT.getId());
            } else {
                throw new IllegalStateException(result.getMessage());
            }
        }
    }

    public static void onServerStopped(@NotNull MinecraftServer server) {
        save(server);

        ConfigStore.shutdown();
        WarpsStore.shutdown();
        api().getTeleportRequestManager().shutdown();
        PlayerDataStore.shutdown();

        HelpfulCommands.server = null;
        serverWorldPath = null;
    }

    public static void save(@NotNull MinecraftServer server) {
        trySave("config", ConfigStore::flush);
        trySave("warps", WarpsStore::flush);
        PlayerDataStore.flush();
    }

    public static void onServerTick(@NotNull MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) {
            api().getTeleportRequestManager().removeExpiredRequests();
        }
    }

    public static void onPlayerJoin(@NotNull ServerPlayer player) {
        if (!PlayerDataStore.load(player.getUUID())) {
            CommandSourceStack source = player.createCommandSourceStack();

            player.sendSystemMessage(CommandFeedback.errorMessage(
                    source,
                    Constants.MOD_ID + ".error.player_data_unavailable",
                    Components.player(source, player)
            ));
        }
    }

    public static void onPlayerLeave(@NotNull ServerPlayer player) {
        UUID uuid = player.getUUID();
        api().getTeleportRequestManager().onPlayerLeave(uuid);
        PlayerDataStore.unload(uuid);
    }

    public static void onPlayerDeath(@NotNull ServerPlayer player) {
        PlayerDataStore.onDeath(player.getUUID());
    }

    public static void registerCommands(
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection selection
    ) {
        api().getCommandManager().registerCommands(dispatcher, buildContext, selection);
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

package com.expecticament.helpfulcommands;

import com.expecticament.helpfulcommands.permission.ModulePermissionCheck;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.NotNull;

@Mod(Constants.MOD_ID)
public class HelpfulCommandsNeoForge {
    public HelpfulCommandsNeoForge(@NotNull IEventBus modEventBus) {
        HelpfulCommands.init();

        modEventBus.addListener(this::onRegister);

        IEventBus eventBus = NeoForge.EVENT_BUS;
        eventBus.addListener(this::onServerStarting);
        eventBus.addListener(this::onServerStopped);
        eventBus.addListener(this::onLevelSave);
        eventBus.addListener(this::onServerTick);
        eventBus.addListener(this::onRegisterCommands);
        eventBus.addListener(this::onPlayerLoggedIn);
        eventBus.addListener(this::onPlayerLoggedOut);
        eventBus.addListener(EventPriority.LOWEST, this::onLivingDeath);
    }

    private void onRegister(@NotNull RegisterEvent event) {
        event.register(
                Registries.PERMISSION_CHECK_TYPE,
                ModulePermissionCheck.ID,
                () -> ModulePermissionCheck.MAP_CODEC
        );
    }

    private void onServerStarting(@NotNull ServerStartingEvent event) {
        HelpfulCommands.onServerStarting(event.getServer());
    }

    private void onServerStopped(@NotNull ServerStoppedEvent event) {
        HelpfulCommands.onServerStopped(event.getServer());
    }

    private void onLevelSave(@NotNull LevelEvent.Save event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            HelpfulCommands.save(level.getServer());
        }
    }

    private void onServerTick(@NotNull ServerTickEvent.Post event) {
        HelpfulCommands.onServerTick(event.getServer());
    }

    private void onRegisterCommands(@NotNull RegisterCommandsEvent event) {
        HelpfulCommands.registerCommands(event.getDispatcher(), event.getBuildContext(), event.getCommandSelection());
    }

    private void onPlayerLoggedIn(@NotNull PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HelpfulCommands.onPlayerJoin(player);
        }
    }

    private void onPlayerLoggedOut(@NotNull PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HelpfulCommands.onPlayerLeave(player);
        }
    }

    private void onLivingDeath(@NotNull LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        HelpfulCommands.onPlayerDeath(player);
    }
}

package com.expecticament.helpfulcommands;

import com.expecticament.helpfulcommands.permission.ModulePermissionCheck;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;

public class HelpfulCommandsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        HelpfulCommands.init();

        Registry.register(
                BuiltInRegistries.PERMISSION_CHECK_TYPE,
                ModulePermissionCheck.ID,
                ModulePermissionCheck.MAP_CODEC
        );

        ServerLifecycleEvents.SERVER_STARTING.register(HelpfulCommands::onServerStarting);
        ServerLifecycleEvents.SERVER_STOPPED.register(HelpfulCommands::onServerStopped);
        ServerLifecycleEvents.BEFORE_SAVE.register((server, b, b1) -> HelpfulCommands.save(server));
        ServerTickEvents.END_SERVER_TICK.register(HelpfulCommands::onServerTick);

        CommandRegistrationCallback.EVENT.register(HelpfulCommands::registerCommands);

        ServerPlayerEvents.JOIN.register(HelpfulCommands::onPlayerJoin);
        ServerPlayerEvents.LEAVE.register(HelpfulCommands::onPlayerLeave);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer player) {
                HelpfulCommands.onPlayerDeath(player);
            }
        });
    }
}

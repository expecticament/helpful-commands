package com.expecticament.helpfulcommands.command;

import com.expecticament.helpfulcommands.api.command.CommandManager;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.command.HcCommandCategory;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.api.module.ModuleManager;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.command.abilities.*;
import com.expecticament.helpfulcommands.command.entities.*;
import com.expecticament.helpfulcommands.command.inventory.*;
import com.expecticament.helpfulcommands.command.general.*;
import com.expecticament.helpfulcommands.command.fun.*;
import com.expecticament.helpfulcommands.command.teleportation.*;
import com.expecticament.helpfulcommands.command.world.*;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;

public final class CommandManagerImpl implements CommandManager {
    private final Map<String, HcCommand> commands = new LinkedHashMap<>();
    private final Map<String, Function<HcCommand, BaseCommand>> factories = new HashMap<>();
    private final Map<String, HcCommandCategory> categories = new LinkedHashMap<>();

    private final ModuleManager moduleManager;

    public CommandManagerImpl(@NotNull ModuleManager moduleManager) {
        this.moduleManager = moduleManager;

        registerCategory(HcCommandCategory.GENERAL);
        registerCategory(HcCommandCategory.ABILITIES);
        registerCategory(HcCommandCategory.INVENTORY);
        registerCategory(HcCommandCategory.TELEPORTATION);
        registerCategory(HcCommandCategory.ENTITIES);
        registerCategory(HcCommandCategory.WORLD);
        registerCategory(HcCommandCategory.FUN);


        registerCommand(HcCommand.HELPFULCOMMANDS, HelpfulCommandsCommand::new);

        registerCommand(HcCommand.FLY, FlyCommand::new);
        registerCommand(HcCommand.GOD, GodCommand::new);
        registerCommand(HcCommand.SPEED, SpeedCommand::new);
        registerCommand(HcCommand.REACH, ReachCommand::new);

        registerCommand(HcCommand.HAT, HatCommand::new);
        registerCommand(HcCommand.ECHEST, EchestCommand::new);
        registerCommand(HcCommand.INVSEE, InvseeCommand::new);
        registerCommand(HcCommand.MORE, MoreCommand::new);
        registerCommand(HcCommand.RENAME, RenameCommand::new);
        registerCommand(HcCommand.REPAIR, RepairCommand::new);
        registerCommand(HcCommand.SMELT, SmeltCommand::new);
        registerCommand(HcCommand.DISENCHANT, DisenchantCommand::new);

        registerCommand(HcCommand.HOME, HomeCommand::new);
        registerCommand(HcCommand.HOMES, HomesCommand::new);
        registerCommand(HcCommand.WARP, WarpCommand::new);
        registerCommand(HcCommand.WARPS, WarpsCommand::new);
        registerCommand(HcCommand.TPA, command ->
                new TeleportRequestCommand(command, TeleportRequestType.TPA));
        registerCommand(HcCommand.TPAHERE, command ->
                new TeleportRequestCommand(command, TeleportRequestType.TPAHERE));
        registerCommand(HcCommand.TPACCEPT, TeleportResponseCommand::new);
        registerCommand(HcCommand.TPDENY, TeleportResponseCommand::new);
        registerCommand(HcCommand.TPCANCEL, TpcancelCommand::new);
        registerCommand(HcCommand.JUMP, JumpCommand::new);
        registerCommand(HcCommand.DIMENSION, DimensionCommand::new);
        registerCommand(HcCommand.SPAWN, SpawnCommand::new);
        registerCommand(HcCommand.DEATHPOS, DeathposCommand::new);

        registerCommand(HcCommand.COORDS, CoordsCommand::new);
        registerCommand(HcCommand.GM, GmCommand::new);
        registerCommand(HcCommand.HEAL, HealCommand::new);
        registerCommand(HcCommand.FEED, FeedCommand::new);
        registerCommand(HcCommand.DMG, DmgCommand::new);
        registerCommand(HcCommand.IGNITE, IgniteCommand::new);
        registerCommand(HcCommand.EXTINGUISH, ExtinguishCommand::new);
        registerCommand(HcCommand.NEAR, NearCommand::new);

        registerCommand(HcCommand.DAY, command -> new TimeCommand(command, 1000));
        registerCommand(HcCommand.NIGHT, command -> new TimeCommand(command, 13000));
        registerCommand(HcCommand.KILLITEMS, KillitemsCommand::new);
        registerCommand(HcCommand.LIGHTNING, LightningCommand::new);
        registerCommand(HcCommand.EXPLOSION, ExplosionCommand::new);
        registerCommand(HcCommand.FIREBALL, FireballCommand::new);

        registerCommand(HcCommand.COINFLIP, CoinflipCommand::new);
    }

    @Override
    public @NotNull List<HcCommand> getCommands() {
        return List.copyOf(commands.values());
    }

    @Override
    public @Nullable HcCommand getCommand(@NotNull String name) {
        return commands.get(name);
    }

    @Override
    public @NotNull Map<HcCommandCategory, List<HcCommand>> getCommandsByCategory() {
        Map<HcCommandCategory, List<HcCommand>> result = new LinkedHashMap<>();
        for (HcCommandCategory category : categories.values()) {
            List<HcCommand> list = new ArrayList<>();
            for (HcCommand command : commands.values()) {
                if (command.getCategory().getId().equals(category.getId())) {
                    list.add(command);
                }
            }
            if (!list.isEmpty()) {
                result.put(category, List.copyOf(list));
            }
        }

        return Collections.unmodifiableMap(result);
    }

    @Override
    public @NotNull List<HcCommandCategory> getCategories() {
        return List.copyOf(categories.values());
    }

    @Override
    public @Nullable HcCommandCategory getCategory(@NotNull String id) {
        return categories.get(id);
    }

    public void registerCommands(
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection selection
    ) {
        for (HcCommand command : commands.values()) {
            factories.get(command.getName()).apply(command).register(dispatcher, buildContext, selection);
        }
    }

    private void registerCommand(@NotNull HcCommand command, @NotNull Function<HcCommand, BaseCommand> factory) {
        String categoryId = command.getCategory().getId();
        if (!categories.containsKey(categoryId)) {
            throw new IllegalStateException("Command category not found: " + categoryId);
        }

        HcModule module = command.getModule();
        if (module != null) {
            String moduleId = module.getId();
            if (moduleManager.getModule(moduleId) == null) {
                throw new IllegalStateException("Module not found: " + moduleId);
            }
        }

        String name = command.getName();
        if (commands.putIfAbsent(name, command) != null) {
            throw new IllegalStateException("Command '" + name + "' is already registered");
        }

        factories.put(name, factory);
    }

    private void registerCategory(@NotNull HcCommandCategory category) {
        String id = category.getId();
        if (categories.putIfAbsent(id, category) != null) {
            throw new IllegalStateException("Command category '" + id + "' is already registered");
        }
    }
}

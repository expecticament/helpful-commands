package com.expecticament.helpfulcommands.command;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import com.expecticament.helpfulcommands.platform.Services;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public abstract class BaseCommand {
    private final HcCommand hcCommand;
    private final Predicate<CommandSourceStack> rootRequirement;

    public BaseCommand(@NotNull HcCommand hcCommand) {
        this(hcCommand, null);
    }

    public BaseCommand(@NotNull HcCommand hcCommand, @Nullable PermissionRequirement permission) {
        this.hcCommand = hcCommand;

        HcModule module = hcCommand.getModule();

        this.rootRequirement = Services.PLATFORM.createCommandRequirement(
                (playerUuid, permissions) -> {
                    if (module != null && !HelpfulCommands.api().getModuleManager().isModuleEnabled(module.getId())) {
                        return false;
                    }

                    return permission == null || permission.check(playerUuid, permissions);
                }
        );
    }

    protected abstract void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    );

    protected static @NotNull ServerPlayer requirePlayer(
            @NotNull CommandSourceStack source
    ) throws CommandSyntaxException {
        return source.getPlayerOrException();
    }

    public void register(
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        String commandName = hcCommand.getName();
        LiteralArgumentBuilder<CommandSourceStack> argumentBuilder = Commands
                .literal(commandName)
                .requires(rootRequirement);
        buildTree(argumentBuilder, dispatcher, buildContext, commandSelection);
        LiteralCommandNode<CommandSourceStack> node = dispatcher.register(argumentBuilder);

        if (commandName.equals(HcCommand.HELPFULCOMMANDS.getName())) {
            LiteralArgumentBuilder<CommandSourceStack> aliasBuilder = Commands
                    .literal(Constants.MOD_SHORT_ID)
                    .requires(rootRequirement);

            // https://github.com/Mojang/brigadier/issues/46
            Command<CommandSourceStack> command = node.getCommand();
            if (command != null) {
                aliasBuilder.executes(command);
            }

            aliasBuilder.redirect(node);
            dispatcher.register(aliasBuilder);
        }
    }

    public @NotNull HcCommand getHcCommand() {
        return hcCommand;
    }

    public @NotNull Predicate<CommandSourceStack> getRootRequirement() {
        return rootRequirement;
    }

    protected @NotNull String getBaseTranslationKey() {
        return Constants.MOD_ID + ".commands." + hcCommand.getName();
    }
}

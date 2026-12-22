package com.expecticament.helpfulcommands.command;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.permission.ModulePermissionCheck;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import org.jetbrains.annotations.NotNull;

public abstract class BaseCommand {
    private final @NotNull HcCommand hcCommand;
    private final @NotNull PermissionCheck rootPermissionCheck;

    public BaseCommand(@NotNull HcCommand hcCommand, @NotNull PermissionCheck rootPermissionCheck) {
        this.hcCommand = hcCommand;

        HcModule module = hcCommand.getModule();
        this.rootPermissionCheck = module == null
                ? rootPermissionCheck
                : new ModulePermissionCheck(module.getId(), rootPermissionCheck);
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
        LiteralArgumentBuilder<CommandSourceStack> argumentBuilder = Commands.literal(commandName)
                .requires(Commands.hasPermission(rootPermissionCheck));
        buildTree(argumentBuilder, dispatcher, buildContext, commandSelection);
        LiteralCommandNode<CommandSourceStack> node = dispatcher.register(argumentBuilder);

        if (commandName.equals(HcCommand.HELPFULCOMMANDS.getName())) {
            LiteralArgumentBuilder<CommandSourceStack> aliasBuilder = Commands.literal(Constants.MOD_SHORT_ID)
                    .requires(Commands.hasPermission(rootPermissionCheck));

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

    public @NotNull PermissionCheck getRootPermissionCheck() {
        return rootPermissionCheck;
    }

    protected @NotNull String getBaseTranslationKey() {
        return Constants.MOD_ID + ".commands." + hcCommand.getName();
    }
}

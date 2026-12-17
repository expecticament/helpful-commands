package com.expecticament.helpfulcommands.util;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class CommandDispatcherUtil {
    private CommandDispatcherUtil() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull Map<String, Set<String>> getAliasesByCommand(
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher
    ) {
        Map<String, Set<String>> map = new HashMap<>();
        CommandNode<CommandSourceStack> root = dispatcher.getRoot();

        for (CommandNode<CommandSourceStack> child : root.getChildren()) {
            if (!(child instanceof LiteralCommandNode<?>) || child.isFork()) {
                continue;
            }

            CommandNode<CommandSourceStack> redirect = child.getRedirect();
            if (redirect == null || redirect == child || root.getChild(redirect.getName()) != redirect) {
                continue;
            }

            map
                    .computeIfAbsent(redirect.getName(), ignored -> new HashSet<>())
                    .add(child.getName());
        }

        Map<String, Set<String>> copy = new HashMap<>();
        for (Map.Entry<String, Set<String>> entry : map.entrySet()) {
            copy.put(entry.getKey(), Set.copyOf(entry.getValue()));
        }

        return Collections.unmodifiableMap(copy);
    }

    public static void sendCommands(@NotNull MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            server.getCommands().sendCommands(player);
        }
    }
}

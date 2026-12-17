package com.expecticament.helpfulcommands.api.command;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public interface CommandManager {
    @NotNull List<HcCommand> getCommands();

    @Nullable HcCommand getCommand(@NotNull String name);

    @NotNull Map<HcCommandCategory, List<HcCommand>> getCommandsByCategory();

    @NotNull List<HcCommandCategory> getCategories();

    @Nullable HcCommandCategory getCategory(@NotNull String id);
}

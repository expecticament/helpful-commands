package com.expecticament.helpfulcommands.command.suggestion;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class ModuleSuggestionProvider implements ServerOnlyCustomSuggestion {
    @Override
    public @NotNull CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        Stream<String> ids = HelpfulCommands.api().getModuleManager().getModules().stream().map(HcModule::getId);
        return SuggestionContext.suggest(ids, builder);
    }
}

package com.expecticament.helpfulcommands.command.suggestion;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.style.HcStyle;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class StyleSuggestionProvider implements ServerOnlyCustomSuggestion {
    @Override
    public @NotNull CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        Stream<Identifier> ids = HelpfulCommands.api().getStyleManager().getStyles().stream().map(HcStyle::getId);
        return SuggestionContext.suggestResource(ids, builder);
    }
}

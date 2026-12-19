package com.expecticament.helpfulcommands.command.suggestion;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.home.error.HomeError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class HomeSuggestionProvider implements ServerOnlyCustomSuggestion {
    @Override
    public @NotNull CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        if (!(context.getSource().entity() instanceof ServerPlayer player)) {
            return builder.buildFuture();
        }

        Result<List<HcHome>, HomeError> result = HelpfulCommands.api()
                .getHomeManager()
                .getHomes(player.getUUID());

        if (!result.isSuccess()) {
            return builder.buildFuture();
        }

        Stream<String> names = result.getValue().stream().map(HcHome::getName);

        return SuggestionContext.suggest(names, builder);
    }
}

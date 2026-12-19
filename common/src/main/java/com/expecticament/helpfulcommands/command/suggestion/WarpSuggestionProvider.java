package com.expecticament.helpfulcommands.command.suggestion;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

public final class WarpSuggestionProvider implements ServerOnlyCustomSuggestion {
    private final BiPredicate<PermissionSet, HcWarp> canSuggest;

    public WarpSuggestionProvider(BiPredicate<PermissionSet, HcWarp> canSuggest) {
        this.canSuggest = canSuggest;
    }

    @Override
    public @NotNull CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        Stream<String> names = HelpfulCommands.api().getWarpManager().getWarps().stream()
                .filter(warp -> canSuggest.test(context.getSource().permissions(), warp))
                .map(HcWarp::getName);

        return SuggestionContext.suggest(names, builder);
    }
}

package com.expecticament.helpfulcommands.command.suggestion;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.api.warp.error.WarpError;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionSet;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

public final class WarpSuggestionProvider implements ServerOnlyCustomSuggestion {
    private final BiPredicate<PermissionSet, HcWarp> canSuggest;

    public WarpSuggestionProvider(@NotNull BiPredicate<PermissionSet, HcWarp> canSuggest) {
        this.canSuggest = canSuggest;
    }

    @Override
    public @NotNull CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        Result<List<HcWarp>, WarpError> result = HelpfulCommands.api().getWarpManager().getWarps();
        if (!result.isSuccess()) {
            return builder.buildFuture();
        }

        Stream<String> names = result.getValue().stream()
                .filter(warp -> canSuggest.test(context.getSource().permissions(), warp))
                .map(HcWarp::getName);

        return SuggestionContext.suggest(names, builder);
    }
}

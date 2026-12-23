package com.expecticament.helpfulcommands.command.suggestion;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.api.warp.error.WarpError;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import java.util.stream.Stream;

public final class WarpSuggestionProvider implements ServerOnlyCustomSuggestion {
    private final BiPredicate<CommandSourceStack, HcWarp> canSuggest;

    public WarpSuggestionProvider(@NotNull BiPredicate<CommandSourceStack, HcWarp> canSuggest) {
        this.canSuggest = canSuggest;
    }

    @Override
    public @NotNull CompletableFuture<Suggestions> generate(
            @NotNull MinecraftServer server,
            @NotNull CommandContext<? extends SuggestionContext> context,
            @NotNull SuggestionsBuilder builder
    ) {
        if (!(context.getSource().entity() instanceof ServerPlayer player)) {
            return builder.buildFuture();
        }

        Result<List<HcWarp>, WarpError> result = HelpfulCommands.api().getWarpManager().getWarps();
        if (!result.isSuccess()) {
            return builder.buildFuture();
        }

        CommandSourceStack source = player.createCommandSourceStack();
        Stream<String> names = result.getValue().stream()
                .filter(warp -> canSuggest.test(source, warp))
                .map(HcWarp::getName);

        return SuggestionContext.suggest(names, builder);
    }
}

package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

record AffectedItem(@NotNull ServerPlayer player, @NotNull Component originalItem) {
    static @NotNull CommandFeedback<AffectedItem, Component> feedback(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            @NotNull StyleColor affectedColor
    ) {
        return new CommandFeedback<>(
                source,
                baseTranslationKey,
                affectedColor,
                null,
                AffectedItem::player,
                entry -> new ComponentBuilder(source)
                        .appendComponent(Components.player(source, entry.player()))
                        .appendLiteral(": ")
                        .appendComponent(entry.originalItem())
                        .build()
        );
    }
}

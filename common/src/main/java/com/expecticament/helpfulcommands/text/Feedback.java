package com.expecticament.helpfulcommands.text;

import com.expecticament.helpfulcommands.api.style.StyleColor;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.NotNull;

@Deprecated
public final class Feedback {
    private Feedback() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull Component singularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            boolean singular,
            @NotNull Component... args
    ) {
        return singularOrPlural(source, baseTranslationKey, singular, Components.colorStyle(StyleColor.BODY), args);
    }

    public static @NotNull Component singularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            boolean singular,
            @NotNull Style style,
            @NotNull Component... args
    ) {
        String key = baseTranslationKey + "." + (singular ? "singular" : "plural");
        return new ComponentBuilder(source)
                .appendTranslatable(key, style, args)
                .build();
    }

    public static @NotNull Component singularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            long n,
            @NotNull Component... args
    ) {
        return singularOrPlural(source, baseTranslationKey, n, Components.colorStyle(StyleColor.BODY), args);
    }

    public static @NotNull Component singularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            long n,
            @NotNull Style style,
            @NotNull Component... args
    ) {
        String translationKey = baseTranslationKey + "." + (n == 1 ? "singular" : "plural");
        return new ComponentBuilder(source)
                .appendTranslatable(translationKey, style, args)
                .build();
    }

    public static @NotNull Component errorMessage(
            @NotNull CommandSourceStack source,
            @NotNull String translationKey,
            @NotNull Component... args
    ) {
        return new ComponentBuilder(source)
                .appendTranslatable(translationKey, Components.colorStyle(StyleColor.ERROR), args)
                .build();
    }

    public static @NotNull Component successMessage(
            @NotNull CommandSourceStack source,
            @NotNull String translationKey,
            @NotNull Component... args
    ) {
        return new ComponentBuilder(source)
                .appendTranslatable(translationKey, Components.colorStyle(StyleColor.SUCCESS), args)
                .build();
    }

    public static @NotNull Component successMessageSingularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            boolean singular,
            @NotNull Component... args
    ) {
        return singularOrPlural(source, baseTranslationKey, singular, Components.colorStyle(StyleColor.SUCCESS), args);
    }

    public static @NotNull Component successMessageSingularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            long n,
            @NotNull Component... args
    ) {
        return singularOrPlural(source, baseTranslationKey, n, Components.colorStyle(StyleColor.SUCCESS), args);
    }
}

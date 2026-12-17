package com.expecticament.helpfulcommands.text;

import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Builds a {@link MutableComponent} with support for server-side translations.
 *
 * <p>The root component uses {@link StyleColor#BODY} by default.
 * Use {@link #setStyle(Style)} to override it.</p>
 */
public final class ComponentBuilder {
    private final String lang;
    private final MutableComponent component;

    /**
     * Creates a builder for the specified language.
     *
     * @param lang the language code (e.g. {@code "en_us"}), or a blank string to use the fallback language
     */
    public ComponentBuilder(@NotNull String lang) {
        this.lang = !lang.isBlank() ? lang : TranslationManager.getFallbackLang();
        this.component = Component.empty().setStyle(Components.colorStyle(StyleColor.BODY));
    }

    /**
     * Creates a builder using the command source's language.
     *
     * @param source the command source, or {@code null} to use the fallback language
     */
    public ComponentBuilder(@Nullable CommandSourceStack source) {
        this(resolveLang(source != null ? source.getPlayer() : null));
    }

    /**
     * Creates a builder using the specified player's language.
     *
     * @param player the player, or {@code null} to use the fallback language
     */
    public ComponentBuilder(@Nullable ServerPlayer player) {
        this(resolveLang(player));
    }

    private static @NotNull String resolveLang(@Nullable ServerPlayer player) {
        return player != null ? player.clientInformation().language().toLowerCase() : "";
    }

    /**
     * Appends literal text.
     *
     * @param text the text to append
     * @return this builder
     */
    public @NotNull ComponentBuilder appendLiteral(@NotNull String text) {
        return appendLiteral(text, Style.EMPTY);
    }

    /**
     * Appends literal text with the specified style.
     *
     * @param text  the text to append
     * @param style the style to apply to the text
     * @return this builder
     */
    public @NotNull ComponentBuilder appendLiteral(@NotNull String text, @NotNull Style style) {
        component.append(Component.literal(text).setStyle(style));
        return this;
    }

    /**
     * Appends a translated message in the builder's language.
     *
     * <p>Supports sequential ({@code %s}) and indexed ({@code %1$s}, {@code %2$s}, etc.) placeholders.
     * Extra arguments are ignored. Placeholders without corresponding arguments are removed.</p>
     *
     * @param key  the translation key
     * @param args the components used to replace placeholders
     * @return this builder
     */
    public @NotNull ComponentBuilder appendTranslatable(@NotNull String key, @NotNull Component... args) {
        return appendTranslatable(key, Style.EMPTY, args);
    }

    /**
     * Appends a translated message in the builder's language with the specified style.
     *
     * <p>Supports sequential ({@code %s}) and indexed ({@code %1$s}, {@code %2$s}, etc.) placeholders.
     * Extra arguments are ignored. Placeholders without corresponding arguments are removed.</p>
     *
     * @param key   the translation key
     * @param style the style to apply to the translated text, excluding replacement components
     * @param args  the components used to replace placeholders
     * @return this builder
     */
    public @NotNull ComponentBuilder appendTranslatable(
            @NotNull String key,
            @NotNull Style style,
            @NotNull Component... args
    ) {
        String translated = TranslationManager.translate(lang, key);
        int i = 0;
        int sequentialPlaceholderCount = 0;

        while (i < translated.length()) {
            int percentIndex = translated.indexOf('%', i);
            if (percentIndex < 0) {
                component.append(Component.literal(translated.substring(i)).setStyle(style));
                break;
            }

            // text before '%'
            if (percentIndex > i) {
                component.append(Component.literal(translated.substring(i, percentIndex)).setStyle(style));
            }

            // sequential placeholder (%s)
            if (percentIndex + 1 < translated.length() && translated.charAt(percentIndex + 1) == 's') {
                appendArg(args, sequentialPlaceholderCount);
                sequentialPlaceholderCount++;
                i = percentIndex + 2;
                continue;
            }

            // indexed placeholder (%1$s)
            int j = percentIndex + 1;
            if (j < translated.length() && Character.isDigit(translated.charAt(j))) {
                int digitStartIndex = j;
                while (j < translated.length() && Character.isDigit(translated.charAt(j))) {
                    j++;
                }
                if (j + 1 < translated.length() && translated.charAt(j) == '$' && translated.charAt(j + 1) == 's') {
                    int argNumber = Integer.parseInt(translated.substring(digitStartIndex, j)) - 1;
                    appendArg(args, argNumber);
                    i = j + 2;
                    continue;
                }
            }

            component.append(Component.literal("%").setStyle(style));
            i = percentIndex + 1;
        }

        return this;
    }

    private void appendArg(@NotNull Component[] args, int index) {
        if (index >= 0 && index < args.length) {
            component.append(args[index]);
        }
    }

    /**
     * Appends an existing component.
     *
     * @param other the component to append
     * @return this builder
     */
    public @NotNull ComponentBuilder appendComponent(@NotNull Component other) {
        this.component.append(other);
        return this;
    }

    /**
     * Appends a single space.
     *
     * @return this builder
     */
    public @NotNull ComponentBuilder appendWhitespace() {
        return appendLiteral(" ");
    }

    /**
     * Appends a newline character.
     *
     * @return this builder
     */
    public @NotNull ComponentBuilder appendNewline() {
        return appendLiteral("\n");
    }

    /**
     * Sets the style of the root component.
     *
     * @param style the style to apply
     * @return this builder
     */
    public @NotNull ComponentBuilder setStyle(@NotNull Style style) {
        component.setStyle(style);
        return this;
    }

    /**
     * Returns the assembled component.
     *
     * @return the assembled component
     */
    public @NotNull MutableComponent build() {
        return component;
    }
}

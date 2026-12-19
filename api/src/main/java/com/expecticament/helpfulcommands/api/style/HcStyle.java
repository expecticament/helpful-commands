package com.expecticament.helpfulcommands.api.style;

import com.expecticament.helpfulcommands.api.style.builtin.DefaultStyle;
import com.expecticament.helpfulcommands.api.style.builtin.MinimalStyle;
import com.expecticament.helpfulcommands.api.util.ValidationRules;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

public final class HcStyle {
    public static final HcStyle DEFAULT = builtIn(DefaultStyle.ID, DefaultStyle.colors(), DefaultStyle.symbols());
    public static final HcStyle MINIMAL = builtIn(MinimalStyle.ID, MinimalStyle.colors(), MinimalStyle.symbols());

    private final Identifier id;
    private final Map<StyleColor, TextColor> colors;
    private final Map<StyleSymbol, String> symbols;
    private final boolean builtIn;
    private final String nameTranslationKey;
    private final String descriptionTranslationKey;

    public HcStyle(
            @NotNull Identifier id,
            @NotNull Map<StyleColor, TextColor> colors,
            @NotNull Map<StyleSymbol, String> symbols
    ) {
        this(id, colors, symbols, false);
    }

    private HcStyle(
            @NotNull Identifier id,
            @NotNull Map<StyleColor, TextColor> colors,
            @NotNull Map<StyleSymbol, String> symbols,
            boolean builtIn
    ) {
        this.id = ValidationRules.requireValidId(id, builtIn);
        this.colors = Map.copyOf(colors);
        this.symbols = Map.copyOf(symbols);
        this.builtIn = builtIn;
        this.nameTranslationKey = id.getNamespace() + ".style." + id.getPath();
        this.descriptionTranslationKey = this.nameTranslationKey + ".description";
    }

    private static HcStyle builtIn(
            @NotNull Identifier id,
            @NotNull Map<StyleColor, TextColor> colors,
            @NotNull Map<StyleSymbol, String> symbols
    ) {
        return new HcStyle(id, colors, symbols, true);
    }

    public @NotNull Identifier getId() {
        return id;
    }

    public @NotNull Map<StyleColor, TextColor> getColors() {
        return colors;
    }

    public @NotNull Map<StyleSymbol, String> getSymbols() {
        return symbols;
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public @NotNull String getNameTranslationKey() {
        return nameTranslationKey;
    }

    public @NotNull String getDescriptionTranslationKey() {
        return descriptionTranslationKey;
    }

    @Override
    public String toString() {
        return id.toString();
    }
}

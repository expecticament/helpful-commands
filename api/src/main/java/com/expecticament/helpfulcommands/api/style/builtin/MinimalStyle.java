package com.expecticament.helpfulcommands.api.style.builtin;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

public final class MinimalStyle {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(HelpfulCommandsAPI.MOD_ID, "minimal");

    private MinimalStyle() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull Map<StyleColor, TextColor> colors() {
        Map<StyleColor, TextColor> colors = new EnumMap<>(StyleColor.class);

        colors.put(StyleColor.PRIMARY, TextColor.WHITE);
        colors.put(StyleColor.SECONDARY, TextColor.WHITE);
        colors.put(StyleColor.TERTIARY, TextColor.GRAY);

        colors.put(StyleColor.BODY, TextColor.WHITE);
        colors.put(StyleColor.SUBTLE, TextColor.GRAY);
        colors.put(StyleColor.FADED, TextColor.DARK_GRAY);

        colors.put(StyleColor.SUCCESS, TextColor.WHITE);
        colors.put(StyleColor.WARNING, TextColor.YELLOW);
        colors.put(StyleColor.ERROR, TextColor.RED);

        colors.put(StyleColor.ENABLED, TextColor.GREEN);
        colors.put(StyleColor.DISABLED, TextColor.RED);

        colors.put(StyleColor.AVAILABLE, TextColor.GREEN);
        colors.put(StyleColor.UNAVAILABLE, TextColor.RED);

        colors.put(StyleColor.RESTRICTED, TextColor.RED);
        colors.put(StyleColor.UNRESTRICTED, TextColor.GREEN);

        colors.put(StyleColor.AFFECTED_NEUTRAL, TextColor.WHITE);
        colors.put(StyleColor.AFFECTED_POSITIVE, TextColor.WHITE);
        colors.put(StyleColor.AFFECTED_NEGATIVE, TextColor.WHITE);

        colors.put(StyleColor.AXIS_X, TextColor.WHITE);
        colors.put(StyleColor.AXIS_Y, TextColor.WHITE);
        colors.put(StyleColor.AXIS_Z, TextColor.WHITE);

        colors.put(StyleColor.LINK, TextColor.WHITE);

        colors.put(StyleColor.PAGINATION_MARKER_ACTIVE, TextColor.WHITE);
        colors.put(StyleColor.PAGINATION_MARKER_INACTIVE, TextColor.GRAY);
        colors.put(StyleColor.PAGINATION_ARROW_ACTIVE, TextColor.WHITE);
        colors.put(StyleColor.PAGINATION_ARROW_INACTIVE, TextColor.DARK_GRAY);
        colors.put(StyleColor.PAGINATION_DECORATION, TextColor.DARK_GRAY);

        colors.put(StyleColor.TITLE_PRIMARY, TextColor.WHITE);
        colors.put(StyleColor.TITLE_SECONDARY, TextColor.GRAY);

        colors.put(StyleColor.SECTION, TextColor.WHITE);

        colors.put(StyleColor.LIST_ENTRY, TextColor.GRAY);

        colors.put(StyleColor.BUTTON_PRIMARY, TextColor.WHITE);
        colors.put(StyleColor.BUTTON_SECONDARY, TextColor.WHITE);
        colors.put(StyleColor.BUTTON_DANGEROUS_ACTION, TextColor.RED);
        colors.put(StyleColor.BUTTON_INACTIVE, TextColor.DARK_GRAY);

        colors.put(StyleColor.MODULE, TextColor.GRAY);

        colors.put(StyleColor.ALIAS, TextColor.GRAY);

        return Map.copyOf(colors);
    }

    public static @NotNull Map<StyleSymbol, String> symbols() {
        Map<StyleSymbol, String> symbols = new EnumMap<>(StyleSymbol.class);

        symbols.put(StyleSymbol.PAGINATION_PREV, "<");
        symbols.put(StyleSymbol.PAGINATION_NEXT, ">");
        symbols.put(StyleSymbol.PAGINATION_MARKER, "•");
        symbols.put(StyleSymbol.PAGINATION_DECORATION, "------");

        symbols.put(StyleSymbol.TITLE_PREFIX, "[");
        symbols.put(StyleSymbol.TITLE_SEPARATOR, "-");
        symbols.put(StyleSymbol.TITLE_SUFFIX, "]");

        symbols.put(StyleSymbol.SECTION, ">");
        symbols.put(StyleSymbol.LIST_STARTING, "┏");
        symbols.put(StyleSymbol.LIST_TRAILING, "┠›");
        symbols.put(StyleSymbol.LIST_ENDING, "┗›");
        symbols.put(StyleSymbol.BULLET_POINT, "-");

        return Map.copyOf(symbols);
    }
}

package com.expecticament.helpfulcommands.api.style.builtin;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;

public final class DefaultStyle {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(HelpfulCommandsAPI.MOD_ID, "default");

    private DefaultStyle() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull Map<StyleColor, TextColor> colors() {
        Map<StyleColor, TextColor> colors = new EnumMap<>(StyleColor.class);

        colors.put(StyleColor.PRIMARY, TextColor.GOLD);
        colors.put(StyleColor.SECONDARY, TextColor.AQUA);
        colors.put(StyleColor.TERTIARY, TextColor.YELLOW);

        colors.put(StyleColor.BODY, TextColor.WHITE);
        colors.put(StyleColor.SUBTLE, TextColor.GRAY);
        colors.put(StyleColor.FADED, TextColor.DARK_GRAY);

        colors.put(StyleColor.SUCCESS, TextColor.GREEN);
        colors.put(StyleColor.WARNING, TextColor.YELLOW);
        colors.put(StyleColor.ERROR, TextColor.RED);

        colors.put(StyleColor.ENABLED, TextColor.GREEN);
        colors.put(StyleColor.DISABLED, TextColor.RED);

        colors.put(StyleColor.AVAILABLE, TextColor.GREEN);
        colors.put(StyleColor.UNAVAILABLE, TextColor.RED);

        colors.put(StyleColor.RESTRICTED, TextColor.RED);
        colors.put(StyleColor.UNRESTRICTED, TextColor.GREEN);

        colors.put(StyleColor.AFFECTED_NEUTRAL, TextColor.YELLOW);
        colors.put(StyleColor.AFFECTED_POSITIVE, TextColor.GREEN);
        colors.put(StyleColor.AFFECTED_NEGATIVE, TextColor.RED);

        colors.put(StyleColor.AXIS_X, TextColor.RED);
        colors.put(StyleColor.AXIS_Y, TextColor.GREEN);
        colors.put(StyleColor.AXIS_Z, TextColor.AQUA);

        colors.put(StyleColor.LINK, colors.get(StyleColor.SECONDARY));

        colors.put(StyleColor.PAGINATION_MARKER_ACTIVE, colors.get(StyleColor.PRIMARY));
        colors.put(StyleColor.PAGINATION_MARKER_INACTIVE, colors.get(StyleColor.SUBTLE));
        colors.put(StyleColor.PAGINATION_ARROW_ACTIVE, colors.get(StyleColor.SECONDARY));
        colors.put(StyleColor.PAGINATION_ARROW_INACTIVE, colors.get(StyleColor.SUBTLE));
        colors.put(StyleColor.PAGINATION_DECORATION, colors.get(StyleColor.FADED));

        colors.put(StyleColor.TITLE_PRIMARY, TextColor.GOLD);
        colors.put(StyleColor.TITLE_SECONDARY, TextColor.AQUA);

        colors.put(StyleColor.SECTION, colors.get(StyleColor.TITLE_PRIMARY));

        colors.put(StyleColor.LIST_ENTRY, colors.get(StyleColor.TERTIARY));

        colors.put(StyleColor.BUTTON_PRIMARY, colors.get(StyleColor.SECONDARY));
        colors.put(StyleColor.BUTTON_SECONDARY, colors.get(StyleColor.TERTIARY));
        colors.put(StyleColor.BUTTON_DANGEROUS_ACTION, TextColor.fromRgb(0xEE222C));
        colors.put(StyleColor.BUTTON_INACTIVE, colors.get(StyleColor.SUBTLE));

        colors.put(StyleColor.MODULE, TextColor.fromRgb(0xFF6A00));

        colors.put(StyleColor.ALIAS, TextColor.fromRgb(0x8BB3FF));

        return Map.copyOf(colors);
    }

    public static @NotNull Map<StyleSymbol, String> symbols() {
        Map<StyleSymbol, String> symbols = new EnumMap<>(StyleSymbol.class);

        symbols.put(StyleSymbol.CROSS, "❌");
        symbols.put(StyleSymbol.CHECKMARK, "✔");

        symbols.put(StyleSymbol.INFO, "ℹ");
        symbols.put(StyleSymbol.EXCLAMATION, "❗");

        symbols.put(StyleSymbol.ARROW_RIGHT, "➡");

        symbols.put(StyleSymbol.TELEPORT, "\uD83C\uDF00");
        symbols.put(StyleSymbol.CLAIM, "\uD83D\uDCE5");
        symbols.put(StyleSymbol.EDIT, "\uD83D\uDD8D");
        symbols.put(StyleSymbol.RESET, "⬅");
        symbols.put(StyleSymbol.REMOVE, "\uD83D\uDDD1");

        symbols.put(StyleSymbol.MESSAGE, "✉");

        symbols.put(StyleSymbol.PAGINATION_PREV, "◀");
        symbols.put(StyleSymbol.PAGINATION_NEXT, "▶");
        symbols.put(StyleSymbol.PAGINATION_MARKER, "◆");
        symbols.put(StyleSymbol.PAGINATION_DECORATION, "▬▬▬▬▬▬");

        symbols.put(StyleSymbol.TITLE_PREFIX, "«");
        symbols.put(StyleSymbol.TITLE_SEPARATOR, "||");
        symbols.put(StyleSymbol.TITLE_SUFFIX, "»");

        symbols.put(StyleSymbol.SECTION, "->");
        symbols.put(StyleSymbol.LIST_STARTING, "┏");
        symbols.put(StyleSymbol.LIST_TRAILING, "┠›");
        symbols.put(StyleSymbol.LIST_ENDING, "┗›");
        symbols.put(StyleSymbol.BULLET_POINT, "•");
        symbols.put(StyleSymbol.SEPARATOR, "|");

        symbols.put(StyleSymbol.BUTTON_PREFIX, "[");
        symbols.put(StyleSymbol.BUTTON_SUFFIX, "]");
        symbols.put(StyleSymbol.BUTTON_SEPARATOR, " ");

        symbols.put(StyleSymbol.MODULE_PREFIX, "[");
        symbols.put(StyleSymbol.MODULE_SUFFIX, "]");
        symbols.put(StyleSymbol.MODULE_SEPARATOR, " ");

        symbols.put(StyleSymbol.ALIAS_PREFIX, "(");
        symbols.put(StyleSymbol.ALIAS_SUFFIX, ")");

        return Map.copyOf(symbols);
    }
}

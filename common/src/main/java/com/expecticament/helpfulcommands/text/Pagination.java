package com.expecticament.helpfulcommands.text;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleManager;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Function;

/**
 * Utility methods for building paginated messages with navigation controls.
 */
public final class Pagination {
    private Pagination() {
        throw new AssertionError("This class cannot be instantiated");
    }

    /**
     * Builds a paginated message with navigation controls.
     *
     * @param <T>               the type of the entries
     * @param source            the command source used for translations
     * @param entries           the complete list of entries
     * @param page              the requested page number, starting at 1. Out-of-range values are clamped
     * @param pageSize          the maximum number of entries per page
     * @param entryRenderer     the function that converts each entry into a component
     * @param pageCommandFormat the command format used for navigation, with {@code %d} as the page number
     *                          placeholder (e.g. {@code "/helpfulcommands commands %d"})
     * @return the rendered page, including navigation controls if there is more than one page
     * @throws IllegalArgumentException if {@code pageSize} is less than 1
     */
    public static <T> @NotNull Component of(
            @NotNull CommandSourceStack source,
            @NotNull List<T> entries,
            int page,
            int pageSize,
            @NotNull Function<T, Component> entryRenderer,
            @NotNull String pageCommandFormat
    ) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be >= 1");
        }

        int pageCount = getPageCount(entries.size(), pageSize);
        int currentPage = clampPage(page, pageCount);

        MutableComponent message = Component.empty();
        if (!entries.isEmpty()) {
            int from = (currentPage - 1) * pageSize;
            int to = Math.min(from + pageSize, entries.size());

            for (int i = from; i < to; i++) {
                if (i > from) {
                    message.append("\n");
                }

                message.append(entryRenderer.apply(entries.get(i)));
            }
        }

        if (pageCount > 1) {
            if (!entries.isEmpty()) {
                message.append("\n");
            }

            message.append(getControls(source, currentPage, pageCount, pageCommandFormat));
        }

        return message;
    }

    /**
     * Calculates the number of pages required to display all entries.
     *
     * @param totalEntries the total number of entries
     * @param pageSize     the maximum number of entries per page
     * @return the number of pages, with a minimum of 1
     * @throws IllegalArgumentException if {@code pageSize} is less than 1
     */
    public static int getPageCount(int totalEntries, int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("pageSize must be >= 1");
        }
        if (totalEntries <= 0) {
            return 1;
        }

        return (totalEntries + pageSize - 1) / pageSize;
    }

    /**
     * Clamps a page number to the available page range.
     *
     * @param page      the requested page number
     * @param pageCount the total number of pages
     * @return a page number between 1 and {@code pageCount} (inclusive)
     * @throws IllegalArgumentException if {@code pageCount} is less than 1
     */
    public static int clampPage(int page, int pageCount) {
        return Math.clamp(page, 1, pageCount);
    }

    private static @NotNull MutableComponent getControls(
            @NotNull CommandSourceStack source,
            int currentPage,
            int pageCount,
            @NotNull String pageCommandFormat
    ) {
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();
        String decoration = styleManager.getSymbol(StyleSymbol.PAGINATION_DECORATION);
        Style decorationStyle = Components.colorStyle(StyleColor.PAGINATION_DECORATION);

        MutableComponent component = Component.literal("\n" + decoration)
                .append(Component.literal(" "))
                .append(arrow(
                        source,
                        true,
                        currentPage > 1,
                        currentPage - 1,
                        pageCommandFormat)
                )
                .append(Component.literal(" "))
                .setStyle(decorationStyle);

        for (int p = 1; p <= pageCount; p++) {
            if (p > 1) {
                component.append(Component.literal(" "));
            }
            component.append(pageMarker(source, p, p == currentPage, pageCommandFormat));
        }

        component.append(Component.literal(" "))
                .append(arrow(
                        source,
                        false,
                        currentPage < pageCount,
                        currentPage + 1,
                        pageCommandFormat)
                )
                .append(Component.literal(" "))
                .append(Component.literal(decoration).setStyle(decorationStyle));

        return component;
    }

    private static @NotNull MutableComponent arrow(
            @NotNull CommandSourceStack source,
            boolean previous,
            boolean enabled,
            int targetPage,
            @NotNull String pageCommandFormat
    ) {
        String hoverKey = Constants.MOD_ID + ".pagination." + (previous ? "previous" : "next");
        ClickEvent clickEvent = enabled ? clickToPage(pageCommandFormat, targetPage) : null;
        HoverEvent hoverEvent = enabled
                ? new HoverEvent.ShowText(new ComponentBuilder(source).appendTranslatable(hoverKey).build())
                : null;

        return Components.button(
                "",
                previous ? StyleSymbol.PAGINATION_PREV : StyleSymbol.PAGINATION_NEXT,
                clickEvent,
                hoverEvent,
                enabled ? StyleColor.PAGINATION_ARROW_ACTIVE : StyleColor.PAGINATION_ARROW_INACTIVE
        );
    }

    private static @NotNull MutableComponent pageMarker(
            @NotNull CommandSourceStack source,
            int page,
            boolean active,
            @NotNull String pageCommandFormat
    ) {
        if (active) {
            return Component
                    .literal(Integer.toString(page))
                    .setStyle(Components.colorStyle(StyleColor.PAGINATION_MARKER_ACTIVE, true));
        }

        String marker = HelpfulCommands.api().getStyleManager().getSymbol(StyleSymbol.PAGINATION_MARKER);
        HoverEvent hover = new HoverEvent.ShowText(new ComponentBuilder(source)
                .appendTranslatable(
                        Constants.MOD_ID + ".pagination.goto",
                        Component.literal(Integer.toString(page))
                )
                .build()
        );

        return Component.literal(marker).setStyle(Components.colorStyle(StyleColor.PAGINATION_MARKER_INACTIVE)
                        .withClickEvent(clickToPage(pageCommandFormat, page))
                        .withHoverEvent(hover)
        );
    }

    private static @NotNull ClickEvent clickToPage(@NotNull String pageCommandFormat, int page) {
        return new ClickEvent.RunCommand(pageCommandFormat.formatted(page));
    }
}

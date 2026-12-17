package com.expecticament.helpfulcommands.api.style;

import com.expecticament.helpfulcommands.api.style.error.StyleRegisterError;
import com.expecticament.helpfulcommands.api.style.error.StyleSetError;
import com.expecticament.helpfulcommands.api.util.Result;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface StyleManager {
    @NotNull List<HcStyle> getStyles();

    @Nullable HcStyle getStyle(@NotNull Identifier id);

    @NotNull Result<HcStyle, StyleRegisterError> registerStyle(@NotNull HcStyle style);

    @NotNull HcStyle getActiveStyle();

    @NotNull Result<HcStyle, StyleSetError> setActiveStyle(@NotNull Identifier id);

    /**
     * Get a color from the active style, falling back to the default style.
     */
    @NotNull TextColor getColor(@NotNull StyleColor color);

    /**
     * Get a symbol from the active style, falling back to the default style.
     */
    @NotNull String getSymbol(@NotNull StyleSymbol symbol);
}

package com.expecticament.helpfulcommands.style;

import com.expecticament.helpfulcommands.api.style.HcStyle;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleManager;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import com.expecticament.helpfulcommands.api.style.error.StyleRegisterError;
import com.expecticament.helpfulcommands.api.style.error.StyleSetError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.config.ConfigStore;
import com.expecticament.helpfulcommands.config.StyleConfig;
import com.expecticament.helpfulcommands.platform.Services;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class StyleManagerImpl implements StyleManager {
    private final Map<Identifier, HcStyle> styles = new LinkedHashMap<>();
    private HcStyle active;

    public StyleManagerImpl() {
        registerBuiltInStyle(HcStyle.DEFAULT);
        registerBuiltInStyle(HcStyle.MINIMAL);

        this.active = HcStyle.DEFAULT;
    }

    @Override
    public @NotNull List<HcStyle> getStyles() {
        return List.copyOf(styles.values());
    }

    @Override
    public @Nullable HcStyle getStyle(@NotNull Identifier id) {
        return styles.get(id);
    }

    @Override
    public @NotNull Result<HcStyle, StyleRegisterError> registerStyle(@NotNull HcStyle style) {
        Identifier id = style.getId();
        String namespace = id.getNamespace();

        if (!style.isBuiltIn() && !Services.PLATFORM.isModLoaded(namespace)) {
            return Result.failure(StyleRegisterError.MOD_NOT_LOADED, "Mod '" + namespace + "' is not loaded");
        }

        if (styles.putIfAbsent(id, style) != null) {
            return Result.failure(StyleRegisterError.ALREADY_REGISTERED, "Style '" + id + "' is already registered");
        }

        // TODO: read translation keys from the registering mod

        return Result.success(style);
    }

    @Override
    public @NotNull HcStyle getActiveStyle() {
        return active;
    }

    @Override
    public @NotNull Result<HcStyle, StyleSetError> setActiveStyle(@NotNull Identifier id) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(StyleSetError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        HcStyle style = styles.get(id);
        if (style == null) {
            return Result.failure(StyleSetError.NOT_FOUND, "Style not found: '" + id + "'");
        }

        active = style;

        StyleConfig config = ConfigStore.read().getStyle();
        if (!config.getActive().equals(id)) {
            config.setActive(id);
            ConfigStore.markDirty();
        }

        return Result.success(style);
    }

    @Override
    public @NotNull TextColor getColor(@NotNull StyleColor color) {
        TextColor result = active.getColors().get(color);
        if (result != null) {
            return result;
        }
        result = HcStyle.DEFAULT.getColors().get(color);
        if (result != null) {
            return result;
        }

        throw new IllegalStateException("Default style is missing '" + color + "' color");
    }

    @Override
    public @NotNull String getSymbol(@NotNull StyleSymbol symbol) {
        String result = active.getSymbols().get(symbol);
        if (result != null) {
            return result;
        }
        result = HcStyle.DEFAULT.getSymbols().get(symbol);
        if (result != null) {
            return result;
        }

        throw new IllegalStateException("Default style is missing '" + symbol + "' symbol");
    }

    private void registerBuiltInStyle(@NotNull HcStyle style) {
        Result<HcStyle, StyleRegisterError> result = registerStyle(style);
        if (!result.isSuccess()) {
            throw new IllegalStateException(result.getMessage());
        }
    }
}

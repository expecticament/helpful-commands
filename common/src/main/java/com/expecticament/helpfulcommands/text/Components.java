package com.expecticament.helpfulcommands.text;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.api.style.HcStyle;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleManager;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.warp.WarpPermissions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.*;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;

public final class Components {
    private Components() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull Component title(@NotNull String primary) {
        return title(primary, null);
    }

    public static @NotNull Component title(@NotNull String primary, @Nullable String secondary) {
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();

        String prefix = styleManager.getSymbol(StyleSymbol.TITLE_PREFIX);
        String suffix = styleManager.getSymbol(StyleSymbol.TITLE_SUFFIX);
        Style primaryStyle = colorStyle(StyleColor.TITLE_PRIMARY, true);

        MutableComponent component = Component.literal("\n")
                .append(Component.literal(prefix + " ").setStyle(primaryStyle))
                .append(Component.literal(primary).setStyle(primaryStyle));

        if (secondary != null && !secondary.isBlank()) {
            String separator = styleManager.getSymbol(StyleSymbol.TITLE_SEPARATOR);
            Style secondaryStyle = colorStyle(StyleColor.TITLE_SECONDARY);

            component
                    .append(Component.literal(" " + separator + " ").setStyle(secondaryStyle))
                    .append(Component.literal(secondary).setStyle(secondaryStyle));
        }

        return component
                .append(Component.literal(" " + suffix).setStyle(primaryStyle))
                .append("\n");
    }

    public static @NotNull Component section(@NotNull String label) {
        Style primary = colorStyle(StyleColor.SECTION);
        return Component.literal("\n%s %s\n".formatted(HelpfulCommands.api().getStyleManager().getSymbol(StyleSymbol.SECTION), label)).setStyle(primary);
    }

    public static @NotNull Component link(@NotNull CommandSourceStack source, @NotNull String text, @NotNull URI uri) {
        return Component.literal(text).setStyle(colorStyle(StyleColor.LINK, false, false, true)
                .withHoverEvent(new HoverEvent.ShowText(new ComponentBuilder(source)
                        .appendTranslatable(Constants.MOD_ID + ".hover.link")
                        .build())
                )
                .withClickEvent(new ClickEvent.OpenUrl(uri))
        );
    }

    public static @NotNull MutableComponent button(@NotNull String label, @NotNull StyleSymbol icon, @Nullable ClickEvent clickEvent) {
        return button(label, icon, clickEvent, null, StyleColor.BUTTON_PRIMARY);
    }

    public static @NotNull MutableComponent button(@NotNull String label, @NotNull StyleSymbol icon, @Nullable ClickEvent clickEvent, @Nullable HoverEvent hoverEvent) {
        return button(label, icon, clickEvent, hoverEvent, StyleColor.BUTTON_PRIMARY);
    }

    public static @NotNull MutableComponent button(@NotNull String label, @NotNull StyleSymbol icon, @Nullable ClickEvent clickEvent, @Nullable HoverEvent hoverEvent, @Nullable StyleColor color) {
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();

        String symbol = styleManager.getSymbol(icon);
        boolean appendSeparator = !symbol.isBlank() && !label.isBlank();

        Style style = colorStyle(color != null ? color : StyleColor.BUTTON_PRIMARY).withHoverEvent(hoverEvent).withClickEvent(clickEvent);
        return Component.literal(styleManager.getSymbol(StyleSymbol.BUTTON_PREFIX))
                .append(!symbol.isBlank() ? symbol : "")
                .append(appendSeparator ? styleManager.getSymbol(StyleSymbol.BUTTON_SEPARATOR) : "")
                .append(Component.literal(!label.isBlank() ? label : ""))
                .append(Component.literal(styleManager.getSymbol(StyleSymbol.BUTTON_SUFFIX)))
                .setStyle(style);
    }

    public static @NotNull Component teleportButton(@NotNull CommandSourceStack source, boolean hasPermission, boolean symbolOnly, @NotNull String command) {
        ClickEvent clickEvent = hasPermission ? new ClickEvent.RunCommand(command) : null;
        ComponentBuilder hoverBuilder = new ComponentBuilder(source);
        if (hasPermission) {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".hover.click_to_teleport");
        } else {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".error.no_permission", colorStyle(StyleColor.ERROR));
        }
        HoverEvent hoverEvent = new HoverEvent.ShowText(hoverBuilder.build());
        StyleColor styleColor = hasPermission ? StyleColor.BUTTON_PRIMARY : StyleColor.BUTTON_INACTIVE;

        return button(symbolOnly ? "" : TranslationManager.translate(source, Constants.MOD_ID + ".common.teleport"), StyleSymbol.TELEPORT, clickEvent, hoverEvent, styleColor);
    }

    public static @NotNull Component claimButton(@NotNull CommandSourceStack source, boolean hasPermission, boolean symbolOnly, @NotNull String command) {
        ClickEvent clickEvent = hasPermission ? new ClickEvent.RunCommand(command) : null;
        ComponentBuilder hoverBuilder = new ComponentBuilder(source);
        if (hasPermission) {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".hover.click_to_claim");
        } else {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".error.no_permission", colorStyle(StyleColor.ERROR));
        }
        HoverEvent hoverEvent = new HoverEvent.ShowText(hoverBuilder.build());
        StyleColor styleColor = hasPermission ? StyleColor.BUTTON_PRIMARY : StyleColor.BUTTON_INACTIVE;

        return button(symbolOnly ? "" : TranslationManager.translate(source, Constants.MOD_ID + ".common.claim"), StyleSymbol.CLAIM, clickEvent, hoverEvent, styleColor);
    }

    public static @NotNull Component editButton(@NotNull CommandSourceStack source, boolean hasPermission, boolean symbolOnly, @NotNull String command) {
        ClickEvent clickEvent = hasPermission ? new ClickEvent.SuggestCommand(command) : null;
        ComponentBuilder hoverBuilder = new ComponentBuilder(source);
        if (hasPermission) {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".hover.click_to_edit");
        } else {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".error.no_permission", colorStyle(StyleColor.ERROR));
        }
        HoverEvent hoverEvent = new HoverEvent.ShowText(hoverBuilder.build());
        StyleColor styleColor = hasPermission ? StyleColor.BUTTON_SECONDARY : StyleColor.BUTTON_INACTIVE;

        return button(symbolOnly ? "" : TranslationManager.translate(source, Constants.MOD_ID + ".common.edit"), StyleSymbol.EDIT, clickEvent, hoverEvent, styleColor);
    }

    public static @NotNull Component removeButton(@NotNull CommandSourceStack source, boolean hasPermission, boolean symbolOnly, @NotNull String command) {
        ClickEvent clickEvent = hasPermission ? new ClickEvent.RunCommand(command) : null;
        ComponentBuilder hoverBuilder = new ComponentBuilder(source);
        if (hasPermission) {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".hover.click_to_remove");
        } else {
            hoverBuilder.appendTranslatable(Constants.MOD_ID + ".error.no_permission", colorStyle(StyleColor.ERROR));
        }
        HoverEvent hoverEvent = new HoverEvent.ShowText(hoverBuilder.build());
        StyleColor styleColor = hasPermission ? StyleColor.BUTTON_DANGEROUS_ACTION : StyleColor.BUTTON_INACTIVE;

        return button(symbolOnly ? "" : TranslationManager.translate(source, Constants.MOD_ID + ".common.remove"), StyleSymbol.REMOVE, clickEvent, hoverEvent, styleColor);
    }

    public static @NotNull Component intoBulletedListEntry(@NotNull Component component) {
        return Component.literal(HelpfulCommands.api().getStyleManager().getSymbol(StyleSymbol.BULLET_POINT))
                .setStyle(colorStyle(StyleColor.LIST_ENTRY))
                .append(" ")
                .append(component);
    }

    public static @NotNull Component module(@NotNull CommandSourceStack source, @NotNull HcModule module) {
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();

        Style style = colorStyle(StyleColor.MODULE);

        String descriptionTrKey = module.getDescriptionTranslationKey();
        String description = TranslationManager.translate(source, descriptionTrKey);
        if (!description.isBlank() && !description.equals(descriptionTrKey)) {
            style = style.withHoverEvent(new HoverEvent.ShowText(new ComponentBuilder(source)
                    .appendLiteral(description)
                    .build())
            );
        }

        return new ComponentBuilder(source)
                .appendLiteral(styleManager.getSymbol(StyleSymbol.MODULE_PREFIX), style)
                .appendLiteral(module.getIcon(), style)
                .appendLiteral(styleManager.getSymbol(StyleSymbol.MODULE_SEPARATOR), style)
                .appendTranslatable(module.getNameTranslationKey(), style)
                .appendLiteral(styleManager.getSymbol(StyleSymbol.MODULE_SUFFIX), style)
                .build();
    }

    public static @NotNull Component module(@NotNull CommandSourceStack source, @NotNull String moduleId) {
        return new ComponentBuilder(source)
                .appendLiteral(moduleId, colorStyle(StyleColor.PRIMARY))
                .build();
    }

    public static @NotNull Component moduleIcon(@NotNull HcModule module, @Nullable HoverEvent hoverEvent) {
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();
        return Component.literal(styleManager.getSymbol(StyleSymbol.MODULE_PREFIX) + module.getIcon() + styleManager.getSymbol(StyleSymbol.MODULE_SUFFIX)).setStyle(colorStyle(StyleColor.MODULE).withHoverEvent(hoverEvent));
    }

    public static @NotNull Component style(@NotNull CommandSourceStack source, @NotNull HcStyle hcStyle) {
        StyleManager manager = HelpfulCommands.api().getStyleManager();

        Style primary = colorStyle(StyleColor.PRIMARY);
        Style subtle = colorStyle(StyleColor.SUBTLE);
        Style faded = colorStyle(StyleColor.FADED);

        String id = hcStyle.getId().toString();

        String nameTranslationKey = hcStyle.getNameTranslationKey();
        String name = TranslationManager.translate(source, nameTranslationKey);
        boolean hasName = !name.isBlank() && !name.equals(nameTranslationKey);
        MutableComponent nameComponent = Component.literal(hasName ? name : id);

        String descriptionTranslationKey = hcStyle.getDescriptionTranslationKey();
        String description = TranslationManager.translate(source, descriptionTranslationKey);

        Component infoSymbol = Component.literal(manager.getSymbol(StyleSymbol.INFO) + " ").setStyle(faded);
        Component namespace = Component.literal(hcStyle.getId().getNamespace()).setStyle(faded);

        ComponentBuilder hover = new ComponentBuilder(source).appendComponent(nameComponent.copy().setStyle(primary));
        if (hasName) {
            hover.appendLiteral(" (" + id + ")", subtle);
        }
        hover.appendNewline();
        if (!description.isBlank() && !description.equals(descriptionTranslationKey)) {
            hover
                    .appendLiteral(description)
                    .appendNewline();
        }
        hover
                .appendNewline()
                .appendComponent(infoSymbol)
                .appendTranslatable(
                        Constants.MOD_ID + ".commands.helpfulcommands.config.style."
                                + (hcStyle.isBuiltIn() ? "builtin" : "from"),
                        faded,
                        namespace
                )
                .appendNewline()
                .appendNewline()
                .appendTranslatable(Constants.MOD_ID + ".hover.click_for_details", subtle);

        return nameComponent.setStyle(primary
                .withHoverEvent(new HoverEvent.ShowText(hover.build()))
                .withClickEvent(new ClickEvent.RunCommand("/helpfulcommands config style info " + id))
        );
    }

    public static @NotNull Component style(@NotNull CommandSourceStack source, @NotNull String styleId) {
        return new ComponentBuilder(source)
                .appendLiteral(styleId, colorStyle(StyleColor.PRIMARY))
                .build();
    }

    public static @NotNull Component player(
            @NotNull CommandSourceStack source,
            @Nullable ServerPlayer player,
            @NotNull String fallbackName
    ) {
        return player != null
                ? player(source, player)
                : player(source, fallbackName);
    }

    public static @NotNull Component player(@NotNull CommandSourceStack source, @NotNull ServerPlayer player) {
        ComponentBuilder builder = new ComponentBuilder(source);

        if (HelpfulCommands.api().getSettingManager().getValueOrDefault(HcSetting.DISPLAY_PLAYER_HEADS)) {
            builder
                    .appendComponent(Component.object(
                            new PlayerSprite(ResolvableProfile.createResolved(player.getGameProfile()), true)
                    ))
                    .appendWhitespace();
        }

        return builder
                .appendComponent(player.getDisplayName())
                .build();
    }

    public static @NotNull Component player(@NotNull CommandSourceStack source, @NotNull String playerName) {
        return Component.literal(playerName).setStyle(colorStyle(StyleColor.PRIMARY));
    }

    public static @NotNull Component entity(@NotNull CommandSourceStack source, @NotNull Entity entity) {
        if (entity instanceof ServerPlayer player) {
            return player(source, player);
        }

        return entity.getDisplayName();
    }

    public static @NotNull Component item(@NotNull ItemStack stack) {
        MutableComponent displayName = stack.getStyledHoverName().copy();

        if (!stack.isEmpty()) {
            displayName.setStyle(displayName.getStyle().withHoverEvent(
                    new HoverEvent.ShowItem(ItemStackTemplate.fromStack(stack))
            ));
        }

        return displayName;
    }

    public static @NotNull Component dimension(@NotNull CommandSourceStack source, @NotNull ResourceKey<Level> levelResourceKey) {
        return Component.literal(levelResourceKey.identifier().toString()).setStyle(colorStyle(StyleColor.PRIMARY));
    }

    public static @NotNull Component location(@NotNull CommandSourceStack source, @NotNull Vec3 position, @NotNull ResourceKey<Level> levelResourceKey) {
        return new ComponentBuilder(source)
                .appendComponent(coordinate(position.x(), StyleColor.AXIS_X))
                .appendWhitespace()
                .appendComponent(coordinate(position.y(), StyleColor.AXIS_Y))
                .appendWhitespace()
                .appendComponent(coordinate(position.z(), StyleColor.AXIS_Z))
                .appendWhitespace()
                .appendLiteral("(")
                .appendComponent(dimension(source, levelResourceKey))
                .appendLiteral(")")
                .build();
    }

    public static @NotNull Component locationDetails(
            @NotNull CommandSourceStack source,
            @NotNull Vec3 position,
            @NotNull ResourceKey<Level> levelResourceKey
    ) {
        Component x = Component.literal("x: ").append(coordinate(position.x(), StyleColor.AXIS_X));
        Component y = Component.literal("y: ").append(coordinate(position.y(), StyleColor.AXIS_Y));
        Component z = Component.literal("z: ").append(coordinate(position.z(), StyleColor.AXIS_Z));
        Component dimension = new ComponentBuilder(source)
                .appendTranslatable(
                        Constants.MOD_ID + ".common.dimension",
                        colorStyle(StyleColor.LIST_ENTRY)
                )
                .appendLiteral(": ", colorStyle(StyleColor.LIST_ENTRY))
                .appendComponent(dimension(source, levelResourceKey))
                .build();

        return new ComponentBuilder(source)
                .appendComponent(intoBulletedListEntry(x))
                .appendNewline()
                .appendComponent(intoBulletedListEntry(y))
                .appendNewline()
                .appendComponent(intoBulletedListEntry(z))
                .appendNewline()
                .appendComponent(intoBulletedListEntry(dimension))
                .build();
    }

    public static @NotNull Component coordinate(double value, @NotNull StyleColor color) {
        String formatted = BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();

        return Component.literal(formatted).setStyle(colorStyle(color));
    }

    public static @NotNull Component home(@NotNull String name) {
        return Component.literal(name).setStyle(colorStyle(StyleColor.PRIMARY));
    }

    public static @NotNull Component home(@NotNull CommandSourceStack source, @NotNull HcHome home) {
        String homeName = home.getName();

        ClickEvent clickEvent = new ClickEvent.RunCommand("/homes info " + homeName);
        HoverEvent hoverEvent = new HoverEvent.ShowText(new ComponentBuilder(source)
                .appendTranslatable(Constants.MOD_ID + ".hover.click_for_details")
                .build()
        );

        return Component
                .literal(homeName)
                .setStyle(colorStyle(StyleColor.PRIMARY).withClickEvent(clickEvent).withHoverEvent(hoverEvent));
    }

    public static @NotNull Component warp(@NotNull String name) {
        return Component.literal(name).setStyle(colorStyle(StyleColor.PRIMARY));
    }

    public static @NotNull Component warp(@NotNull CommandSourceStack source, @NotNull HcWarp warp) {
        return warp(source, warp, WarpPermissions.canViewInfo(source, warp));
    }

    public static @NotNull Component warp(@NotNull CommandSourceStack source, @NotNull HcWarp warp, boolean hasPermission) {
        ClickEvent clickEvent = null;
        ComponentBuilder hoverComponentBuilder = new ComponentBuilder(source);
        String warpName = warp.getName();
        if (hasPermission) {
            clickEvent = new ClickEvent.RunCommand("/warps info " + warpName);
            Style tooltipStyle = colorStyle(StyleColor.BODY);
            String description = warp.getDescription();
            if (!description.isBlank()) {
                hoverComponentBuilder
                        .appendLiteral(description)
                        .appendNewline()
                        .appendNewline();
                tooltipStyle = colorStyle(StyleColor.SUBTLE);
            }
            hoverComponentBuilder.appendTranslatable(Constants.MOD_ID + ".hover.click_for_details", tooltipStyle);
        } else {
            hoverComponentBuilder.appendTranslatable(Constants.MOD_ID + ".commands.warps.error.no_permission.info", colorStyle(StyleColor.ERROR), warp(warpName));
        }

        HoverEvent hoverEvent = new HoverEvent.ShowText(hoverComponentBuilder.build());

        return Component.literal(warpName).setStyle(colorStyle(StyleColor.PRIMARY).withClickEvent(clickEvent).withHoverEvent(hoverEvent));
    }

    public static @NotNull Component warp(@NotNull ServerPlayer player, @NotNull HcWarp warp) {
        return warp(player.createCommandSourceStack(), warp);
    }

    public static @NotNull Style colorStyle(@NotNull StyleColor color) {
        return colorStyle(color, false, false, false);
    }

    public static @NotNull Style colorStyle(@NotNull StyleColor color, boolean bold) {
        return colorStyle(color, bold, false, false);
    }

    public static @NotNull Style colorStyle(@NotNull StyleColor color, boolean bold, boolean italic) {
        return colorStyle(color, bold, italic, false);
    }

    public static @NotNull Style colorStyle(@NotNull StyleColor color, boolean bold, boolean italic, boolean underlined) {
        return Style.EMPTY
                .withColor(HelpfulCommands.api().getStyleManager().getColor(color))
                .withBold(bold)
                .withItalic(italic)
                .withUnderlined(underlined);
    }
}

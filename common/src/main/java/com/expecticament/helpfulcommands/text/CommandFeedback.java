package com.expecticament.helpfulcommands.text;

import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.util.GameRulesUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * Tracks affected entries during a command execution, groups them for hover text,
 * and optionally sends feedback to affected players.
 *
 * <p>Each tracked entry contributes to its group and the overall total.
 * Entries with equal group keys are combined into a single hover entry.
 *
 * @param <T> the type of the tracked entries
 * @param <K> the type of the keys used to group entries
 */
public final class CommandFeedback<T, K> {
    /**
     * Renders the component as-is, ignoring the group count.
     */
    public static final BiFunction<Component, Integer, Component> PLAIN = (component, _) -> component;

    /**
     * Renders the component prefixed with its group count (e.g. {@code 3x Diamond}).
     */
    public static final BiFunction<Component, Integer, Component> COUNTED =
            (name, count) -> Component.literal(count + "x ").append(name);

    /**
     * Renders players individually, and other entities with their group counts (e.g. {@code 3x Zombie}).
     */
    public static final BiFunction<EntityGroup, Integer, Component> ENTITIES =
            (group, count) -> group.player()
                    ? group.name()
                    : COUNTED.apply(group.name(), count);

    private final CommandSourceStack source;
    private final String baseTranslationKey;
    private final StyleColor affectedColor;
    private final boolean commandFeedbackEnabled;

    private final ToIntFunction<T> countExtractor;
    private final @Nullable Function<T, Entity> targetExtractor;
    private final Function<T, K> groupKeyExtractor;

    private final Map<K, Integer> groups = new LinkedHashMap<>();
    private @Nullable T onlyEntry;
    private int total;

    /**
     * Creates a feedback tracker for a single command execution.
     *
     * @param source             the command source used for translations and feedback
     * @param baseTranslationKey the base translation key for command feedback
     * @param affectedColor      the color used for messages sent to affected players
     * @param countExtractor     the function that determines how much each entry contributes to the total,
     *                           or {@code null} to count each entry as one
     * @param targetExtractor    the function that extracts the affected entity from each entry,
     *                           or {@code null} to disable affected feedback
     * @param groupKeyExtractor  the function that determines which group each entry belongs to
     */
    public CommandFeedback(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            @NotNull StyleColor affectedColor,
            @Nullable ToIntFunction<T> countExtractor,
            @Nullable Function<T, Entity> targetExtractor,
            @NotNull Function<T, K> groupKeyExtractor
    ) {
        this.source = source;
        this.baseTranslationKey = baseTranslationKey;
        this.affectedColor = affectedColor;
        this.commandFeedbackEnabled = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        this.countExtractor = countExtractor != null ? countExtractor : _ -> 1;
        this.targetExtractor = targetExtractor;
        this.groupKeyExtractor = groupKeyExtractor;
    }

    /**
     * Creates a feedback tracker for entities.
     *
     * <p>Each entity contributes one to the total.
     *
     * @param <E>                the type of the tracked entities
     * @param source             the command source used for translations and feedback
     * @param baseTranslationKey the base translation key for command feedback
     * @param affectedColor      the color used for messages sent to affected players
     * @return a feedback tracker for entities
     * @see #ENTITIES
     */
    public static <E extends Entity> @NotNull CommandFeedback<E, EntityGroup> entities(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            @NotNull StyleColor affectedColor
    ) {
        return new CommandFeedback<>(
                source,
                baseTranslationKey,
                affectedColor,
                _ -> 1,
                entity -> entity,
                entity -> entityGroup(source, entity)
        );
    }

    /**
     * Creates a feedback tracker for items ({@link ItemEntity}).
     *
     * <p>Items are grouped by their hover names. Each item entity contributes
     * the number of items in its stack to the total.
     *
     * @param source         the command source used for translations and feedback
     * @param baseTranslationKey the base translation key for command feedback
     * @return a feedback tracker for items
     * @see #COUNTED
     */
    public static @NotNull CommandFeedback<ItemEntity, Component> items(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey
    ) {
        return new CommandFeedback<>(
                source,
                baseTranslationKey,
                StyleColor.AFFECTED_NEUTRAL,
                item -> item.getItem().getCount(),
                null,
                item -> item.getItem().getHoverName()
        );
    }

    /**
     * Tracks an entry and sends feedback to the affected player, if applicable.
     *
     * <p>Feedback is sent only if command feedback is enabled, a target extractor
     * is not {@code null}, and the affected entity is a player other than the command executor.
     *
     * <p>The message uses the base translation key with the {@code .affected} suffix.
     *
     * @param entry the entry to track
     * @param args  the translation arguments for the affected player's message
     * @throws IllegalArgumentException if the extracted count is not positive
     * @see #trackSilently(Object)
     */
    public void track(@NotNull T entry, @NotNull Component... args) {
        trackSilently(entry);

        if (commandFeedbackEnabled && targetExtractor != null) {
            Entity target = targetExtractor.apply(entry);
            if (target instanceof ServerPlayer player && player != source.getPlayer()) {
                player.sendSystemMessage(new ComponentBuilder(player)
                        .appendTranslatable(
                                baseTranslationKey + ".affected",
                                Components.colorStyle(affectedColor),
                                args
                        )
                        .build());
            }
        }
    }

    /**
     * Tracks an entry without sending feedback to the affected player.
     *
     * <p>The entry's count is added to its group and the overall total.
     *
     * @param entry the entry to track
     * @throws IllegalArgumentException if the extracted count is not positive
     * @see #track(Object, Component...)
     */
    public void trackSilently(@NotNull T entry) {
        int count = countExtractor.applyAsInt(entry);
        if (count <= 0) {
            throw new IllegalArgumentException("Tracked count must be positive");
        }

        onlyEntry = groups.isEmpty() ? entry : null;

        K key = groupKeyExtractor.apply(entry);
        groups.merge(key, count, Integer::sum);

        total += count;
    }

    /**
     * @return {@code true} if no entries have been tracked, {@code false} otherwise
     */
    public boolean isEmpty() {
        return groups.isEmpty();
    }

    /**
     * Returns the only tracked entry if exactly one entry has been tracked.
     *
     * @return the only tracked entry, or {@code null} if zero or multiple entries were tracked
     */
    public @Nullable T getOnlyEntry() {
        return onlyEntry;
    }

    /**
     * @return the total count across all tracked entries
     */
    public int getTotal() {
        return total;
    }

    /**
     * Builds a component displaying the total count with a hover listing the affected groups.
     *
     * @param entryRenderer the function that converts a group key and its accumulated count
     *                      into a hover entry
     * @return the total count component with hover text
     * @see #PLAIN
     * @see #COUNTED
     * @see #ENTITIES
     */
    public @NotNull Component countComponent(@NotNull BiFunction<K, Integer, Component> entryRenderer) {
        ComponentBuilder hover = new ComponentBuilder(source);
        boolean first = true;

        for (Map.Entry<K, Integer> entry : groups.entrySet()) {
            if (!first) {
                hover.appendNewline();
            }
            first = false;

            hover.appendComponent(entryRenderer.apply(entry.getKey(), entry.getValue()));
        }

        return Component.literal(Integer.toString(total))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY)
                        .withHoverEvent(new HoverEvent.ShowText(hover.build()))
                );
    }

    //region Singular or Plural
    public static @NotNull Component singularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            long count,
            @NotNull Component... args
    ) {
        return singularOrPlural(source, baseTranslationKey, count, Components.colorStyle(StyleColor.BODY), args);
    }

    public static @NotNull Component singularOrPlural(
            @NotNull CommandSourceStack source,
            @NotNull String baseTranslationKey,
            long count,
            @NotNull Style style,
            @NotNull Component... args
    ) {
        return singularOrPlural(source, baseTranslationKey, count == 1, style, args);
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
    //endregion

    //region Success Message
    public @NotNull Component singleSuccessMessage(@NotNull Component... args) {
        ServerPlayer player = source.getPlayer();
        boolean self = player != null
                && onlyEntry != null
                && targetExtractor != null
                && targetExtractor.apply(onlyEntry) == player;
        if (self) {
            return successMessage(
                    source,
                    baseTranslationKey + ".self",
                    Arrays.copyOfRange(args, 1, args.length)
            );
        }

        return successMessage(source, baseTranslationKey + ".other", args);
    }

    public @NotNull Component multipleSuccessMessage(@NotNull Component... args) {
        return successMessage(source, baseTranslationKey + ".others", args);
    }

    public @NotNull Component countSuccessMessage(@NotNull Component... args) {
        return successMessageSingularOrPlural(source, baseTranslationKey, total, args);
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
    //endregion

    public static @NotNull Component errorMessage(
            @NotNull CommandSourceStack source,
            @NotNull String translationKey,
            @NotNull Component... args
    ) {
        return new ComponentBuilder(source)
                .appendTranslatable(translationKey, Components.colorStyle(StyleColor.ERROR), args)
                .build();
    }

    private static @NotNull EntityGroup entityGroup(@NotNull CommandSourceStack source, @NotNull Entity entity) {
        if (entity instanceof ServerPlayer player) {
            return new EntityGroup(Components.player(source, player), true);
        }

        return new EntityGroup(entity.getName(), false);
    }

    public record EntityGroup(@NotNull Component name, boolean player) {}
}

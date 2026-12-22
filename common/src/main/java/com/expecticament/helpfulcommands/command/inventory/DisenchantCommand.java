package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class DisenchantCommand extends BaseCommand {
    private static final PermissionCheck DISENCHANT =
            HcPermissions.require("command.disenchant", PermissionLevel.GAMEMASTERS);

    private static final PermissionCheck DISENCHANT_OTHERS =
            HcPermissions.require("command.disenchant.others", PermissionLevel.GAMEMASTERS);

    private record RemovedEnchantment(@NotNull Holder<Enchantment> enchantment, int level) {
        @NotNull Component name() {
            return Enchantment.getFullname(enchantment, level);
        }
    }

    private record AffectedEntry(
            @NotNull Entity target,
            @NotNull Component item,
            @NotNull List<RemovedEnchantment> removed
    ) {}

    public DisenchantCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, DISENCHANT);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(
                        ctx,
                        null,
                        List.of(requirePlayer(ctx.getSource()))
                ))
                .then(Commands.argument("enchantment", ResourceArgument.resource(Registries.ENCHANTMENT))
                        .executes(ctx -> execute(
                                ctx,
                                ResourceArgument.getEnchantment(ctx, "enchantment"),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(DISENCHANT_OTHERS))
                                .executes(ctx -> execute(
                                        ctx,
                                        ResourceArgument.getEnchantment(ctx, "enchantment"),
                                        EntityArgument.getEntities(ctx, "targets")
                                ))
                        )
                )
                .then(Commands.literal("*")
                        .executes(ctx -> execute(
                                ctx,
                                null,
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(DISENCHANT_OTHERS))
                                .executes(ctx -> execute(
                                        ctx,
                                        null,
                                        EntityArgument.getEntities(ctx, "targets")
                                ))
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable Holder<Enchantment> enchantment,
            @NotNull Collection<? extends Entity> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        boolean selfOnly = targets.size() == 1 && targets.iterator().next() == source.getPlayer();

        CommandFeedback<AffectedEntry, AffectedEntry> feedback = new CommandFeedback<>(
                source,
                getBaseTranslationKey(),
                StyleColor.AFFECTED_NEUTRAL,
                entry -> entry.removed().size(),
                AffectedEntry::target,
                entry -> entry
        );

        for (Entity entity : targets) {
            ItemStack itemStack = entity instanceof ServerPlayer player
                    ? player.getMainHandItem()
                    : entity.getWeaponItem();
            if (itemStack == null || itemStack.isEmpty()) {
                if (selfOnly) {
                    throw CommandExceptions.EMPTY_MAIN_HAND.create(source);
                }
                continue;
            }

            List<RemovedEnchantment> removed = disenchant(itemStack, enchantment);
            if (removed.isEmpty()) {
                continue;
            }

            AffectedEntry entry = new AffectedEntry(entity, Components.item(itemStack), removed);

            if (entity instanceof ServerPlayer player) {
                feedback.track(
                        entry,
                        removedCountComponent(player.createCommandSourceStack(), removed),
                        entry.item()
                );
            } else {
                feedback.trackSilently(entry);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        AffectedEntry entry = feedback.getOnlyEntry();
        if (entry != null && entry.target() == source.getPlayer()) {
            source.sendSuccess(() -> CommandFeedback.successMessageSingularOrPlural(
                    source,
                    getBaseTranslationKey() + ".self",
                    feedback.getTotal(),
                    removedCountComponent(source, entry.removed()),
                    entry.item()
            ), true);
        } else {
            source.sendSuccess(() -> feedback.countSuccessMessage(
                    feedback.countComponent((affected, _) -> hoverEntry(source, affected))
            ), true);
        }

        return feedback.getTotal();
    }

    private static @NotNull List<RemovedEnchantment> disenchant(
            @NotNull ItemStack itemStack,
            @Nullable Holder<Enchantment> enchantment
    ) {
        if (enchantment != null) {
            RemovedEnchantment removed = removeEnchantment(itemStack, enchantment);
            return removed == null ? List.of() : List.of(removed);
        }

        return removeAllEnchantments(itemStack);
    }

    private static @Nullable RemovedEnchantment removeEnchantment(
            @NotNull ItemStack itemStack,
            @NotNull Holder<Enchantment> enchantment
    ) {
        ItemEnchantments current = itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int level = current.getLevel(enchantment);
        if (level <= 0) {
            return null;
        }

        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.set(enchantment, 0);
        itemStack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());

        return new RemovedEnchantment(enchantment, level);
    }

    private static @NotNull List<RemovedEnchantment> removeAllEnchantments(@NotNull ItemStack itemStack) {
        ItemEnchantments current = itemStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (current.isEmpty()) {
            return List.of();
        }

        List<RemovedEnchantment> removed = new ArrayList<>();
        for (Holder<Enchantment> holder : current.keySet()) {
            removed.add(new RemovedEnchantment(holder, current.getLevel(holder)));
        }

        itemStack.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

        return removed;
    }

    private static @NotNull Component removedCountComponent(
            @NotNull CommandSourceStack source,
            @NotNull List<RemovedEnchantment> removed
    ) {
        ComponentBuilder hover = new ComponentBuilder(source);
        boolean first = true;
        for (RemovedEnchantment entry : removed) {
            if (!first) {
                hover.appendNewline();
            }
            first = false;

            hover.appendComponent(entry.name());
        }

        return Component
                .literal(String.valueOf(removed.size()))
                .setStyle(Components
                        .colorStyle(StyleColor.PRIMARY)
                        .withHoverEvent(new HoverEvent.ShowText(hover.build())));
    }

    private static @NotNull Component hoverEntry(@NotNull CommandSourceStack source, @NotNull AffectedEntry entry) {
        Component target = Components.entity(source, entry.target());

        ComponentBuilder enchantments = new ComponentBuilder(source);
        boolean first = true;
        for (RemovedEnchantment removed : entry.removed()) {
            if (!first) {
                enchantments.appendLiteral(", ");
            }
            first = false;
            enchantments.appendComponent(removed.name());
        }

        return new ComponentBuilder(source)
                .appendComponent(target)
                .appendLiteral(": ")
                .appendComponent(entry.item())
                .appendLiteral(" (")
                .appendComponent(enchantments.build())
                .appendLiteral(")")
                .build();
    }
}

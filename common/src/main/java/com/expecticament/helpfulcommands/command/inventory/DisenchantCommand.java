package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Feedback;
import com.expecticament.helpfulcommands.util.GameRulesUtil;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DisenchantCommand extends BaseCommand {
    private static final PermissionCheck DISENCHANT = HcPermissions.require("command.disenchant", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck DISENCHANT_OTHERS = HcPermissions.require("command.disenchant.others", PermissionLevel.GAMEMASTERS);

    private record RemovedEnchantment(@NotNull Holder<Enchantment> enchantment, int level) {
        @NotNull Component name() {
            return Enchantment.getFullname(enchantment, level);
        }
    }

    private record AffectedEntry(@NotNull ItemStack itemStack, @NotNull List<RemovedEnchantment> removed) {}

    private static final Dynamic2CommandExceptionType NO_ENCHANTMENTS = new Dynamic2CommandExceptionType((source, itemStack) ->
            Feedback.errorMessage((CommandSourceStack) source, Constants.MOD_ID + ".commands.disenchant.error.no_enchantments", Components.item((ItemStack) itemStack))
    );
    private static final Dynamic3CommandExceptionType NO_ENCHANTMENT = new Dynamic3CommandExceptionType((source, itemStack, enchantmentName) ->
            Feedback.errorMessage((CommandSourceStack) source, Constants.MOD_ID + ".commands.disenchant.error.no_enchantment", Components.item((ItemStack) itemStack), (Component) enchantmentName)
    );

    public DisenchantCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, DISENCHANT);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .executes(ctx -> executeSelf(ctx, null))
                .then(Commands.argument("enchantment", ResourceArgument.resource(Registries.ENCHANTMENT))
                        .executes(ctx -> executeSelf(ctx, ResourceArgument.getEnchantment(ctx, "enchantment")))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(DISENCHANT_OTHERS))
                                .executes(ctx -> executeOthers(ctx, ResourceArgument.getEnchantment(ctx, "enchantment"), EntityArgument.getEntities(ctx, "targets")))
                        )
                )
                .then(Commands.literal("*")
                        .executes(ctx -> executeSelf(ctx, null))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(DISENCHANT_OTHERS))
                                .executes(ctx -> executeOthers(ctx, null, EntityArgument.getEntities(ctx, "targets")))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx, @Nullable Holder<Enchantment> enchantment) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        ItemStack itemStack = player.getMainHandItem();
        if (itemStack.isEmpty()) {
            throw EMPTY_MAIN_HAND.create(source);
        }

        List<RemovedEnchantment> removed = disenchant(itemStack, enchantment);
        if (removed.isEmpty()) {
            if (enchantment != null) {
                throw NO_ENCHANTMENT.create(source, itemStack, enchantmentNameComponent(enchantment));
            }

            throw NO_ENCHANTMENTS.create(source, itemStack);
        }

        Component message = Feedback.successMessageSingularOrPlural(source, Constants.MOD_ID + ".commands.disenchant.self", removed.size(), removedCountComponent(removed), Components.item(itemStack));

        source.sendSuccess(() -> message, true);

        return removed.size();
    }

    private static int executeOthers(@NotNull CommandContext<CommandSourceStack> ctx, @Nullable Holder<Enchantment> enchantment, @NotNull Collection<? extends Entity> targets) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx, enchantment);
        }

        boolean commandFeedback = GameRulesUtil.isCommandFeedbackEnabled(source.getLevel());
        Map<Entity, AffectedEntry> affected = new LinkedHashMap<>();
        int removedCount = 0;

        for (Entity entity : targets) {
            ItemStack itemStack = entity.getWeaponItem();
            if (itemStack == null || itemStack.isEmpty()) {
                continue;
            }

            List<RemovedEnchantment> removed = disenchant(itemStack, enchantment);
            if (removed.isEmpty()) {
                continue;
            }

            Component itemName = Components.item(itemStack);
            if (commandFeedback && entity instanceof ServerPlayer target && target != sourcePlayer) {
                target.sendSystemMessage(new ComponentBuilder(target)
                        .appendTranslatable(Constants.MOD_ID + ".commands.disenchant.affected." + (removed.size() == 1 ? "singular" : "plural"), Components.colorStyle(StyleColor.AFFECTED_NEUTRAL), removedCountComponent(removed), itemName)
                        .build());
            }

            affected.put(entity, new AffectedEntry(itemStack, removed));

            removedCount += removed.size();
        }

        if (affected.isEmpty()) {
            throw NO_ITEMS_FOUND.create(source);
        }

        Component message = Feedback.successMessageSingularOrPlural(source, Constants.MOD_ID + ".commands.disenchant.others", removedCount, othersCountComponent(source, affected, removedCount));

        source.sendSuccess(() -> message, true);

        return affected.size();
    }

    private static @NotNull List<RemovedEnchantment> disenchant(@NotNull ItemStack itemStack, @Nullable Holder<Enchantment> enchantment) {
        if (enchantment != null) {
            RemovedEnchantment removed = removeEnchantment(itemStack, enchantment);
            return removed == null ? List.of() : List.of(removed);
        }

        return removeAllEnchantments(itemStack);
    }

    private static @Nullable RemovedEnchantment removeEnchantment(@NotNull ItemStack itemStack, @NotNull Holder<Enchantment> enchantment) {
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

    private static @NotNull Component enchantmentNameComponent(@NotNull Holder<Enchantment> enchantment) {
        return Component.literal(enchantment.value().description().getString()).setStyle(Components.colorStyle(StyleColor.PRIMARY));
    }

    private static @NotNull Component removedCountComponent(@NotNull List<RemovedEnchantment> removed) {
        MutableComponent hover = Component.empty();
        boolean first = true;
        for (RemovedEnchantment entry : removed) {
            if (!first) {
                hover.append("\n");
            }
            first = false;

            hover.append(entry.name());
        }

        return Component.literal(String.valueOf(removed.size())).setStyle(Components.colorStyle(StyleColor.PRIMARY).withHoverEvent(new HoverEvent.ShowText(hover)));
    }

    private static @NotNull Component othersCountComponent(@NotNull CommandSourceStack source, @NotNull Map<Entity, AffectedEntry> affected, int removedCount) {
        ComponentBuilder hover = new ComponentBuilder(source);
        boolean first = true;
        for (Map.Entry<Entity, AffectedEntry> entry : affected.entrySet()) {
            if (!first) {
                hover.appendNewline();
            }
            first = false;

            Entity entity = entry.getKey();
            AffectedEntry data = entry.getValue();

            Component entityName = Component.literal(entity.getName().getString()).setStyle(entity.isAlwaysTicking() ? Components.colorStyle(StyleColor.SECONDARY) : Style.EMPTY);
            Component itemName = Components.item(data.itemStack());

            MutableComponent enchantments = Component.empty();
            boolean firstEnchantment = true;
            for (RemovedEnchantment removed : data.removed()) {
                if (!firstEnchantment) {
                    enchantments.append(", ");
                }
                firstEnchantment = false;

                enchantments.append(removed.name());
            }

            hover.appendTranslatable(Constants.MOD_ID + ".commands.disenchant.hover.entry", entityName, itemName, enchantments);
        }

        return Component.literal(String.valueOf(removedCount)).setStyle(Components.colorStyle(StyleColor.PRIMARY).withHoverEvent(new HoverEvent.ShowText(hover.build())));
    }
}

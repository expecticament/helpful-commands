package com.expecticament.helpfulcommands.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class InvseeMenu extends AbstractContainerMenu {
    private static final int SLOT_COUNT = SLOTS_PER_ROW * 5;

    private final Container targetInventory;

    public InvseeMenu(int containerId, @NotNull Inventory viewerInventory, @NotNull Container targetInventory) {
        super(MenuType.GENERIC_9x5, containerId);
        this.targetInventory = targetInventory;

        addStandardInventorySlots(targetInventory, 0, 0);
        addEquipmentRow((ServerPlayer) viewerInventory.player);
        addStandardInventorySlots(viewerInventory, 0, 0);
    }

    Container getTargetInventory() {
        return targetInventory;
    }

    /**
     * Adds the target player's equipment slots and {@link ReadOnlySlot}s.
     *
     * @param viewer the player viewing the inventory, used to localize {@link ReadOnlySlot}s
     */
    private void addEquipmentRow(@NotNull ServerPlayer viewer) {
        SimpleContainer decorations = new SimpleContainer(4);
        addSlot(new ReadOnlySlot(decorations, 0, barrier(viewer)));
        addSlot(new ReadOnlySlot(decorations, 1, infoBook(viewer)));

        for (int i = Inventory.INVENTORY_SIZE; i <= Inventory.SLOT_OFFHAND; i++) {
            addSlot(new Slot(targetInventory, i, 0, 0, Slot.Section.EQUIPMENT));
        }

        addSlot(new ReadOnlySlot(decorations, 2, barrier(viewer)));
        addSlot(new ReadOnlySlot(decorations, 3, barrier(viewer)));
    }

    private static @NotNull ItemStack barrier(@NotNull ServerPlayer viewer) {
        ItemStack barrier = new ItemStack(Items.BARRIER);
        barrier.set(DataComponents.CUSTOM_NAME, new ComponentBuilder(viewer)
                .appendTranslatable(
                        Constants.MOD_ID + ".commands.invsee.empty_slot",
                        Style.EMPTY.withColor(ChatFormatting.RED)
                )
                .build());

        return barrier;
    }

    private static @NotNull ItemStack infoBook(@NotNull ServerPlayer viewer) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.set(DataComponents.CUSTOM_NAME, new ComponentBuilder(viewer)
                .setStyle(Style.EMPTY)
                .appendTranslatable(Constants.MOD_ID + ".commands.invsee.info_slot.name")
                .build());
        book.set(DataComponents.LORE, new ItemLore(List.of(new ComponentBuilder(viewer)
                .setStyle(Style.EMPTY)
                .appendTranslatable(Constants.MOD_ID + ".commands.invsee.info_slot.lore")
                .build())));

        return book;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (targetInventory instanceof Inventory inventory) {
            return inventory.player.isAlive();
        }

        return targetInventory.stillValid(player);
    }

    @Override
    public void clicked(int slotIndex, int button, @NotNull ContainerInput input, @NotNull Player player) {
        super.clicked(slotIndex, button, input, player);

        if (targetInventory instanceof OfflinePlayerInventory offline && !offline.saveChanges()) {
            ServerPlayer viewer = (ServerPlayer) player;
            viewer.sendSystemMessage(CommandFeedback.errorMessage(
                    viewer.createCommandSourceStack(),
                    Constants.MOD_ID + ".commands.invsee.error.save_failed"
            ));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int slotIndex) {
        ItemStack clicked = ItemStack.EMPTY;
        Slot slot = slots.get(slotIndex);
        if (slot.hasItem()) {
            ItemStack stack = slot.getItem();
            clicked = stack.copy();
            if (slotIndex < SLOT_COUNT) {
                if (!moveItemStackTo(stack, SLOT_COUNT, slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!moveItemStackTo(stack, 0, Inventory.INVENTORY_SIZE, false)) {
                return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }

        return clicked;
    }

    private static final class ReadOnlySlot extends Slot {
        private ReadOnlySlot(@NotNull Container container, int index, @NotNull ItemStack stack) {
            super(container, index, 0, 0, Section.CONTAINER);
            set(stack);
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(@NotNull Player player) {
            return false;
        }

        @Override
        public @NotNull ItemStack safeClone(@NotNull Player player) {
            return ItemStack.EMPTY;
        }
    }
}

package com.expecticament.helpfulcommands.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class EchestMenu extends AbstractContainerMenu {
    static final int SLOT_COUNT = SLOTS_PER_ROW * 3;

    private final @Nullable ServerPlayer target;
    private final SimpleContainer targetInventory;

    public EchestMenu(
            int containerId,
            @NotNull Inventory viewerInventory,
            @Nullable ServerPlayer target,
            @NotNull SimpleContainer targetInventory
    ) {
        super(MenuType.GENERIC_9x3, containerId);
        this.target = target;
        this.targetInventory = targetInventory;

        for (int i = 0; i < SLOT_COUNT; i++) {
            addSlot(new Slot(targetInventory, i, 0, 0, Slot.Section.CONTAINER));
        }
        addStandardInventorySlots(viewerInventory, 0, 0);
    }

    @NotNull SimpleContainer getTargetInventory() {
        return targetInventory;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (target != null) {
            return target.isAlive();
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
                    Constants.MOD_ID + ".commands.echest.error.save_failed"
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
            } else if (!moveItemStackTo(stack, 0, SLOT_COUNT, false)) {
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
}

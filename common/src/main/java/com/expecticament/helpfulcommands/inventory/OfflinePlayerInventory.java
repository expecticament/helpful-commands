package com.expecticament.helpfulcommands.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.player.OfflinePlayerDataIO;
import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class OfflinePlayerInventory extends SimpleContainer {
    private static final Codec<List<ItemStackWithSlot>> INVENTORY_CODEC = ItemStackWithSlot.CODEC.listOf();

    public enum Type {
        INVENTORY("Inventory", Inventory.INVENTORY_SIZE),
        ENDER_CHEST("EnderItems", EchestMenu.SLOT_COUNT);

        private final String key;
        private final int size;

        Type(String key, int size) {
            this.key = key;
            this.size = size;
        }
    }

    private final Type type;
    private final MinecraftServer server;
    private final UUID uuid;
    private final RegistryOps<Tag> ops;
    private boolean dirty;
    private boolean saveFailed;

    private OfflinePlayerInventory(
            @NotNull Type type,
            @NotNull MinecraftServer server,
            @NotNull UUID uuid,
            @NotNull RegistryOps<Tag> ops,
            @NotNull CompoundTag data
    ) {
        super(type == Type.INVENTORY ? Inventory.SLOT_OFFHAND + 1 : type.size);
        this.type = type;
        this.server = server;
        this.uuid = uuid;
        this.ops = ops;

        Tag inventory = data.get(type.key);
        if (inventory != null) {
            for (ItemStackWithSlot item : INVENTORY_CODEC.parse(ops, inventory).getOrThrow()) {
                if (item.isValidInContainer(type.size)) {
                    getItems().set(item.slot(), item.stack());
                }
            }
        }

        if (type == Type.ENDER_CHEST) {
            return;
        }

        CompoundTag equipment = getEquipment(data);
        for (int i = Inventory.INVENTORY_SIZE; i <= Inventory.SLOT_OFFHAND; i++) {
            Tag item = equipment.get(Inventory.EQUIPMENT_SLOT_MAPPING.get(i).getName());
            if (item != null) {
                getItems().set(i, ItemStack.CODEC.parse(ops, item).getOrThrow());
            }
        }
    }

    public static @NotNull Optional<OfflinePlayerInventory> open(
            @NotNull MinecraftServer server,
            @NotNull UUID uuid,
            @NotNull Type type
    ) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Container container = switch (player.containerMenu) {
                case InvseeMenu menu -> menu.getTargetInventory();
                case EchestMenu menu -> menu.getTargetInventory();
                default -> null;
            };
            if (container instanceof OfflinePlayerInventory inventory
                    && inventory.type == type
                    && inventory.uuid.equals(uuid)
                    && !inventory.saveFailed) {
                return Optional.of(inventory);
            }
        }

        try {
            RegistryOps<Tag> ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            Optional<CompoundTag> data = OfflinePlayerDataIO.read(server, uuid);
            return data.map(compoundTag -> new OfflinePlayerInventory(type, server, uuid, ops, compoundTag));
        } catch (RuntimeException e) {
            Constants.LOGGER.error("Failed to decode inventory for {}", uuid, e);
            return Optional.empty();
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !saveFailed && server.getPlayerList().getPlayer(uuid) == null;
    }

    @Override
    public void setChanged() {
        dirty = true;
    }

    boolean saveChanges() {
        if (!dirty) {
            return true;
        }

        try {
            CompoundTag data = OfflinePlayerDataIO.read(server, uuid).orElseThrow();
            writeTo(data);
            saveFailed = !OfflinePlayerDataIO.write(server, uuid, data);
        } catch (RuntimeException e) {
            Constants.LOGGER.error("Failed to save inventory for {}", uuid, e);
            saveFailed = true;
        }

        dirty = saveFailed;
        return !saveFailed;
    }

    private static @NotNull CompoundTag getEquipment(@NotNull CompoundTag data) {
        if (!data.contains(LivingEntity.TAG_EQUIPMENT)) {
            return new CompoundTag();
        }
        return data.getCompound(LivingEntity.TAG_EQUIPMENT)
                .orElseThrow(() -> new IllegalArgumentException("Invalid equipment data"));
    }

    private void writeTo(@NotNull CompoundTag data) {
        List<ItemStackWithSlot> items = new ArrayList<>();
        for (int i = 0; i < type.size; i++) {
            ItemStack stack = getItem(i);
            if (!stack.isEmpty()) {
                items.add(new ItemStackWithSlot(i, stack));
            }
        }
        data.put(type.key, INVENTORY_CODEC.encodeStart(ops, items).getOrThrow());
        if (type == Type.ENDER_CHEST) {
            return;
        }

        CompoundTag equipment = getEquipment(data);
        for (int i = Inventory.INVENTORY_SIZE; i <= Inventory.SLOT_OFFHAND; i++) {
            String key = Inventory.EQUIPMENT_SLOT_MAPPING.get(i).getName();
            ItemStack stack = getItem(i);
            if (stack.isEmpty()) {
                equipment.remove(key);
            } else {
                equipment.put(key, ItemStack.CODEC.encodeStart(ops, stack).getOrThrow());
            }
        }
        data.put(LivingEntity.TAG_EQUIPMENT, equipment);
    }
}

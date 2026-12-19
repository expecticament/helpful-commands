package com.expecticament.helpfulcommands.warp;

import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.api.warp.WarpManager;
import com.expecticament.helpfulcommands.api.warp.error.WarpError;
import org.jetbrains.annotations.NotNull;

import java.util.*;

public final class WarpManagerImpl implements WarpManager {
    @Override
    public @NotNull Result<List<HcWarp>, WarpError> getWarps() {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        List<HcWarp> warps = new ArrayList<>();
        for (WarpsStore.WarpEntry entry : WarpsStore.read().getEntries()) {
            warps.add(entry.toWarp());
        }
        warps.sort(Comparator.comparing(HcWarp::getName, String.CASE_INSENSITIVE_ORDER));

        return Result.success(List.copyOf(warps));
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> getWarp(@NotNull String name) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.WarpEntry entry = WarpsStore.read().get(name);
        if (entry == null) {
            return Result.failure(WarpError.NOT_FOUND, "Warp not found: " + name);
        }

        return Result.success(entry.toWarp());
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> addWarp(
            @NotNull String name,
            @NotNull String description,
            @NotNull HcLocation location,
            boolean restricted
    ) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.Warps data = WarpsStore.read();
        WarpsStore.WarpEntry existing = data.get(name);
        if (existing != null) {
            return Result.failure(WarpError.ALREADY_EXISTS, "Warp already exists: " + existing.getName());
        }

        HcWarp warp;
        try {
            warp = new HcWarp(name, description, location, restricted);
        } catch (IllegalArgumentException e) {
            return Result.failure(WarpError.INVALID_ARGUMENT, e.getMessage());
        }
        data.add(new WarpsStore.WarpEntry(warp));
        WarpsStore.markDirty();

        return Result.success(warp);
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> removeWarp(@NotNull String name) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.Warps data = WarpsStore.read();
        WarpsStore.WarpEntry removed = data.remove(name);
        if (removed == null) {
            return Result.failure(WarpError.NOT_FOUND, "Warp not found: " + name);
        }

        WarpsStore.markDirty();

        return Result.success(removed.toWarp());
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> setWarpName(@NotNull String name, @NotNull String newName) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.Warps data = WarpsStore.read();
        WarpsStore.WarpEntry entry = data.get(name);
        if (entry == null) {
            return Result.failure(WarpError.NOT_FOUND, "Warp not found: " + name);
        }
        if (entry.getName().equals(newName)) {
            return Result.failure(WarpError.SAME_NAME, "New warp name is the same: " + newName);
        }

        HcWarp renamed;
        try {
            renamed = new HcWarp(newName, entry.getDescription(), entry.getLocation(), entry.isRestricted());
        } catch (IllegalArgumentException e) {
            return Result.failure(WarpError.INVALID_ARGUMENT, e.getMessage());
        }

        WarpsStore.WarpEntry existing = data.get(renamed.getName());
        if (existing != null && existing != entry) {
            return Result.failure(WarpError.ALREADY_EXISTS, "Warp already exists: " + existing.getName());
        }

        entry.setName(renamed.getName());
        WarpsStore.markDirty();

        return Result.success(renamed);
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> setWarpDescription(@NotNull String name, @NotNull String description) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.Warps data = WarpsStore.read();
        WarpsStore.WarpEntry warpEntry = data.get(name);
        if (warpEntry == null) {
            return Result.failure(WarpError.NOT_FOUND, "Warp not found: " + name);
        }

        HcWarp warp;
        try {
            warp = new HcWarp(warpEntry.getName(), description, warpEntry.getLocation(), warpEntry.isRestricted());
        } catch (IllegalArgumentException e) {
            return Result.failure(WarpError.INVALID_ARGUMENT, e.getMessage());
        }

        String warpDescription = warp.getDescription();
        if (!warpEntry.getDescription().equals(warpDescription)) {
            warpEntry.setDescription(warpDescription);
            WarpsStore.markDirty();
        }

        return Result.success(warp);
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> setWarpLocation(@NotNull String name, @NotNull HcLocation location) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.Warps data = WarpsStore.read();
        WarpsStore.WarpEntry warpEntry = data.get(name);
        if (warpEntry == null) {
            return Result.failure(WarpError.NOT_FOUND, "Warp not found: " + name);
        }

        HcWarp warp;
        try {
            warp = new HcWarp(warpEntry.getName(), warpEntry.getDescription(), location, warpEntry.isRestricted());
        } catch (IllegalArgumentException e) {
            return Result.failure(WarpError.INVALID_ARGUMENT, e.getMessage());
        }

        warpEntry.setLocation(warp.getLocation());
        WarpsStore.markDirty();

        return Result.success(warp);
    }

    @Override
    public @NotNull Result<HcWarp, WarpError> setWarpRestricted(@NotNull String name, boolean restricted) {
        if (!WarpsStore.isInitialized()) {
            return Result.failure(WarpError.NOT_INITIALIZED, "Warp data is not initialized");
        }

        WarpsStore.Warps data = WarpsStore.read();
        WarpsStore.WarpEntry warpEntry = data.get(name);
        if (warpEntry == null) {
            return Result.failure(WarpError.NOT_FOUND, "Warp not found: " + name);
        }

        HcWarp warp;
        try {
            warp = new HcWarp(warpEntry.getName(), warpEntry.getDescription(), warpEntry.getLocation(), restricted);
        } catch (IllegalArgumentException e) {
            return Result.failure(WarpError.INVALID_ARGUMENT, e.getMessage());
        }

        if (warpEntry.isRestricted() != restricted) {
            warpEntry.setRestricted(restricted);
            WarpsStore.markDirty();
        }

        return Result.success(warp);
    }
}

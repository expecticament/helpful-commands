package com.expecticament.helpfulcommands.home;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.home.HomeManager;
import com.expecticament.helpfulcommands.api.home.error.HomeError;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.player.PlayerDataStore;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.Function;

public final class HomeManagerImpl implements HomeManager {
    @Override
    public @NotNull Result<List<HcHome>, HomeError> getHomes(@NotNull UUID uuid) {
        return withPlayerData(uuid, data -> {
            List<HcHome> homes = new ArrayList<>();
            for (PlayerDataStore.HomeEntry entry : data.getHomes().getEntries()) {
                homes.add(entry.toHome());
            }
            homes.sort(Comparator.comparing(HcHome::getName, String.CASE_INSENSITIVE_ORDER));

            return Result.success(List.copyOf(homes));
        });
    }

    @Override
    public @NotNull Result<HcHome, HomeError> getHome(@NotNull UUID uuid, @NotNull String name) {
        return withPlayerData(uuid, data -> {
            PlayerDataStore.HomeEntry entry = data.getHomes().get(name);
            if (entry == null) {
                return Result.failure(HomeError.NOT_FOUND, "Home not found: " + name);
            }

            return Result.success(entry.toHome());
        });
    }

    @Override
    public @NotNull Result<HcHome, HomeError> addHome(
            @NotNull UUID uuid,
            @NotNull String name,
            @NotNull HcLocation location
    ) {
        return withPlayerData(uuid, data -> {
            PlayerDataStore.Homes homes = data.getHomes();

            PlayerDataStore.HomeEntry existing = homes.get(name);
            if (existing != null) {
                return Result.failure(HomeError.ALREADY_EXISTS, "Home already exists: " + existing.getName());
            }

            int limit = HelpfulCommands.api().getSettingManager().getValueOrDefault(HcSetting.HOME_LIMIT, uuid);
            if (homes.getEntries().size() >= limit) {
                return Result.failure(HomeError.LIMIT_REACHED, "Home limit reached: " + limit);
            }

            HcHome home;
            try {
                home = new HcHome(name, location);
            } catch (IllegalArgumentException e) {
                return Result.failure(HomeError.INVALID_ARGUMENT, e.getMessage());
            }

            homes.add(new PlayerDataStore.HomeEntry(home));
            if (!PlayerDataStore.write(uuid, data)) {
                return Result.failure(HomeError.PLAYER_DATA_SAVE_FAILED, "Failed to save player data: " + uuid);
            }

            return Result.success(home);
        });
    }

    @Override
    public @NotNull Result<HcHome, HomeError> removeHome(@NotNull UUID uuid, @NotNull String name) {
        return withPlayerData(uuid, data -> {
            PlayerDataStore.HomeEntry removed = data.getHomes().remove(name);
            if (removed == null) {
                return Result.failure(HomeError.NOT_FOUND, "Home not found: " + name);
            }

            if (!PlayerDataStore.write(uuid, data)) {
                return Result.failure(HomeError.PLAYER_DATA_SAVE_FAILED, "Failed to save player data: " + uuid);
            }

            return Result.success(removed.toHome());
        });
    }

    @Override
    public @NotNull Result<HcHome, HomeError> setHomeName(
            @NotNull UUID uuid,
            @NotNull String name,
            @NotNull String newName
    ) {
        return withPlayerData(uuid, data -> {
            PlayerDataStore.Homes homes = data.getHomes();
            PlayerDataStore.HomeEntry entry = homes.get(name);
            if (entry == null) {
                return Result.failure(HomeError.NOT_FOUND, "Home not found: " + name);
            }
            if (entry.getName().equals(newName)) {
                return Result.failure(HomeError.SAME_NAME, "New home name is the same: " + newName);
            }

            HcHome renamed;
            try {
                renamed = new HcHome(newName, entry.getLocation());
            } catch (IllegalArgumentException e) {
                return Result.failure(HomeError.INVALID_ARGUMENT, e.getMessage());
            }

            PlayerDataStore.HomeEntry existing = homes.get(renamed.getName());
            if (existing != null && existing != entry) {
                return Result.failure(HomeError.ALREADY_EXISTS, "Home already exists: " + existing.getName());
            }

            entry.setName(renamed.getName());
            if (!PlayerDataStore.write(uuid, data)) {
                return Result.failure(HomeError.PLAYER_DATA_SAVE_FAILED, "Failed to save player data: " + uuid);
            }

            return Result.success(renamed);
        });
    }

    @Override
    public @NotNull Result<HcHome, HomeError> setHomeLocation(
            @NotNull UUID uuid,
            @NotNull String name,
            @NotNull HcLocation location
    ) {
        return withPlayerData(uuid, data -> {
            PlayerDataStore.Homes homes = data.getHomes();
            PlayerDataStore.HomeEntry entry = homes.get(name);
            if (entry == null) {
                return Result.failure(HomeError.NOT_FOUND, "Home not found: " + name);
            }

            HcHome home;
            try {
                home = new HcHome(entry.getName(), location);
            } catch (IllegalArgumentException e) {
                return Result.failure(HomeError.INVALID_ARGUMENT, e.getMessage());
            }

            entry.setLocation(home.getLocation());
            if (!PlayerDataStore.write(uuid, data)) {
                return Result.failure(HomeError.PLAYER_DATA_SAVE_FAILED, "Failed to save player data: " + uuid);
            }

            return Result.success(home);
        });
    }

    private static <T> @NotNull Result<T, HomeError> withPlayerData(
            @NotNull UUID uuid,
            @NotNull Function<PlayerDataStore.PlayerData, Result<T, HomeError>> action
    ) {
        if (!PlayerDataStore.isInitialized()) {
            return Result.failure(HomeError.NOT_INITIALIZED, "Player data store is not initialized");
        }

        PlayerDataStore.PlayerData data = PlayerDataStore.read(uuid);
        if (data == null) {
            return Result.failure(HomeError.PLAYER_DATA_UNAVAILABLE, "Player data is unavailable: " + uuid);
        }

        return action.apply(data);
    }
}

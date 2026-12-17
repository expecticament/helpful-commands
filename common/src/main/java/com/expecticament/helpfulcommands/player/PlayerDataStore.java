package com.expecticament.helpfulcommands.player;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.io.JsonIO;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class PlayerDataStore {
    private static final Map<UUID, JsonIO<PlayerData>> LOADED = new HashMap<>();

    private PlayerDataStore() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static final class PlayerData {
        private long life;
        private Preferences preferences = new Preferences();

        public long getLife() {
            return life;
        }

        public void setLife(long life) {
            this.life = life;
        }

        public @NotNull Preferences getPreferences() {
            return preferences;
        }
    }

    public static final class Preferences { }

    public static boolean load(@NotNull UUID uuid) {
        if (LOADED.containsKey(uuid)) {
            return true;
        }

        JsonIO<PlayerData> io = open(uuid);
        if (readFromDisk(io) == null) {
            return false;
        }

        LOADED.put(uuid, io);
        return true;
    }

    public static void unload(@NotNull UUID uuid) {
        JsonIO<PlayerData> io = LOADED.get(uuid);
        if (io == null || !tryFlush(io)) {
            return;
        }

        LOADED.remove(uuid);
    }

    public static @Nullable PlayerData read(@NotNull UUID uuid) {
        JsonIO<PlayerData> io = LOADED.get(uuid);
        return io != null ? io.getData() : readFromDisk(open(uuid));
    }

    public static void write(@NotNull UUID uuid, @NotNull PlayerData data) {
        JsonIO<PlayerData> io = LOADED.get(uuid);
        if (io != null) {
            io.setData(data);
            return;
        }

        io = open(uuid);
        io.setData(data);
        tryFlush(io);
    }

    public static void onDeath(@NotNull UUID uuid) {
        JsonIO<PlayerData> io = LOADED.get(uuid);
        if (io == null) {
            return;
        }

        PlayerData data = io.getData();
        if (data == null) {
            return;
        }

        data.setLife(data.getLife() + 1);
        io.markDirty();
        tryFlush(io);
    }

    public static void flush() {
        LOADED.values().forEach(PlayerDataStore::tryFlush);
    }

    public static void shutdown() {
        LOADED.clear();
    }

    private static @NotNull JsonIO<PlayerData> open(@NotNull UUID uuid) {
        return new JsonIO<>(
                HelpfulCommands.getServerWorldPath().resolve("data").resolve("player"),
                uuid.toString(),
                PlayerData.class
        );
    }

    private static @Nullable PlayerData readFromDisk(@NotNull JsonIO<PlayerData> io) {
        try {
            PlayerData data = io.getData();

            if (data == null) {
                data = new PlayerData();
                io.setData(data);
            }

            return data;
        } catch (RuntimeException e) {
            Constants.LOGGER.error("Failed to read player data from {}", io.getPath(), e);
            return null;
        }
    }

    private static boolean tryFlush(@NotNull JsonIO<PlayerData> io) {
        try {
            io.flush();
            return true;
        } catch (RuntimeException e) {
            Constants.LOGGER.error("Failed to save player data to {}", io.getPath(), e);
            return false;
        }
    }
}

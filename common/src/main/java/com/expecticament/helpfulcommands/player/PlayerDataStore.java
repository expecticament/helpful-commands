package com.expecticament.helpfulcommands.player;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.home.HcHome;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.io.JsonIO;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.*;

public final class PlayerDataStore {
    private static final Map<UUID, JsonIO<PlayerData>> LOADED = new HashMap<>();

    private static @Nullable Path directory;

    private PlayerDataStore() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static final class PlayerData {
        private long life;
        private Preferences preferences = new Preferences();
        private Homes homes = new Homes();

        public long getLife() {
            return life;
        }

        public void setLife(long life) {
            this.life = life;
        }

        public @NotNull Preferences getPreferences() {
            return preferences;
        }

        public @NotNull Homes getHomes() {
            return homes;
        }
    }

    public static final class Preferences { }

    public static final class Homes {
        private long nextId = 1;
        private Map<String, HomeEntry> entries = new LinkedHashMap<>();

        public @Nullable HomeEntry get(long id) {
            return entries.get(Long.toString(id));
        }

        public @Nullable HomeEntry get(@NotNull String name) {
            for (HomeEntry entry : entries.values()) {
                if (entry.getName().equalsIgnoreCase(name)) {
                    return entry;
                }
            }

            return null;
        }

        public long add(@NotNull HomeEntry entry) {
            long id = nextId;

            if (entries.putIfAbsent(Long.toString(id), entry) != null) {
                throw new IllegalStateException("Home ID is already in use: " + id);
            }

            nextId++;
            return id;
        }

        public @Nullable HomeEntry remove(@NotNull String name) {
            String id = null;
            for (Map.Entry<String, HomeEntry> entry : entries.entrySet()) {
                if (entry.getValue().getName().equalsIgnoreCase(name)) {
                    id = entry.getKey();
                    break;
                }
            }
            if (id == null) {
                return null;
            }

            return entries.remove(id);
        }

        public @NotNull Collection<HomeEntry> getEntries() {
            return Collections.unmodifiableCollection(entries.values());
        }

        private void validate() {
            Objects.requireNonNull(entries, "entries must not be null");

            TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (Map.Entry<String, HomeEntry> entry : entries.entrySet()) {
                String id = entry.getKey();
                HomeEntry homeEntry = entry.getValue();

                try {
                    if (homeEntry == null) {
                        throw new IllegalArgumentException("Home must not be null");
                    }

                    HcHome home = homeEntry.toHome();
                    if (!names.add(home.getName())) {
                        throw new IllegalArgumentException("Duplicate home name: " + home.getName());
                    }
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("Invalid home entry '" + id + "'", e);
                }
            }
        }
    }

    public static final class HomeEntry {
        private String name = "";
        private HcLocation location;

        private HomeEntry() {}

        public HomeEntry(@NotNull HcHome home) {
            this.name = home.getName();
            this.location = home.getLocation();
        }

        public @NotNull String getName() {
            return name;
        }

        public void setName(@NotNull String name) {
            this.name = name;
        }

        public @NotNull HcLocation getLocation() {
            return Objects.requireNonNull(location, "Missing location for home '" + name + "'");
        }

        public void setLocation(@NotNull HcLocation location) {
            this.location = location;
        }

        public @NotNull HcHome toHome() {
            return new HcHome(name, getLocation());
        }
    }

    public static boolean isInitialized() {
        return directory != null;
    }

    public static void initialize() {
        directory = HelpfulCommands.getServerWorldPath()
                .resolve("data")
                .resolve("player");
    }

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

    public static boolean write(@NotNull UUID uuid, @NotNull PlayerData data) {
        JsonIO<PlayerData> io = LOADED.get(uuid);
        if (io != null) {
            io.setData(data);
            return true;
        }

        io = open(uuid);
        io.setData(data);
        return tryFlush(io);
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
        directory = null;
    }

    private static @NotNull JsonIO<PlayerData> open(@NotNull UUID uuid) {
        return new JsonIO<>(
                Objects.requireNonNull(directory, "Player data store is not initialized"),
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
            } else {
                validate(data);
            }

            return data;
        } catch (RuntimeException e) {
            Constants.LOGGER.error("Failed to read player data from {}", io.getPath(), e);
            return null;
        }
    }

    private static void validate(@NotNull PlayerData data) {
        Objects.requireNonNull(data.preferences, "preferences must not be null");
        Objects.requireNonNull(data.homes, "homes must not be null");

        data.homes.validate();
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

package com.expecticament.helpfulcommands.warp;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.expecticament.helpfulcommands.api.warp.HcWarp;
import com.expecticament.helpfulcommands.io.JsonIO;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public final class WarpsStore {
    private static final String FILE_NAME = "warps";
    private static JsonIO<Warps> io;

    private WarpsStore() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static class Warps {
        private long nextId = 1;
        private Map<String, WarpEntry> warps = new LinkedHashMap<>();

        public @Nullable WarpEntry get(long id) {
            return warps.get(Long.toString(id));
        }

        public @Nullable WarpEntry get(@NotNull String name) {
            for (WarpEntry entry : warps.values()) {
                if (entry.getName().equalsIgnoreCase(name)) {
                    return entry;
                }
            }

            return null;
        }

        public long add(@NotNull WarpEntry entry) {
            long id = nextId;

            if (warps.putIfAbsent(Long.toString(id), entry) != null) {
                throw new IllegalStateException("Warp ID is already in use: " + id);
            }

            nextId++;
            return id;
        }

        public @Nullable WarpEntry remove(@NotNull String name) {
            String id = null;
            for (Map.Entry<String, WarpEntry> entry : warps.entrySet()) {
                if (entry.getValue().getName().equalsIgnoreCase(name)) {
                    id = entry.getKey();
                    break;
                }
            }
            if (id == null) {
                return null;
            }

            return warps.remove(id);
        }

        public @NotNull Collection<WarpEntry> getEntries() {
            return Collections.unmodifiableCollection(warps.values());
        }
    }

    public static class WarpEntry {
        private String name = "";
        private String description = "";
        private HcLocation location;
        private boolean restricted;

        private WarpEntry() {}

        public WarpEntry(@NotNull HcWarp warp) {
            this.name = warp.getName();
            this.description = warp.getDescription();
            this.location = warp.getLocation();
            this.restricted = warp.isRestricted();
        }

        public @NotNull String getName() {
            return name == null ? "" : name;
        }

        public void setName(@NotNull String name) {
            this.name = name;
        }

        public @NotNull String getDescription() {
            return description;
        }

        public void setDescription(@NotNull String description) {
            this.description = description;
        }

        public @NotNull HcLocation getLocation() {
            return Objects.requireNonNull(location, "Missing location for warp '" + name + "'");
        }

        public void setLocation(@NotNull HcLocation location) {
            this.location = location;
        }

        public boolean isRestricted() {
            return restricted;
        }

        public void setRestricted(boolean restricted) {
            this.restricted = restricted;
        }

        public @NotNull HcWarp toWarp() {
            return new HcWarp(name, description, getLocation(), restricted);
        }
    }

    public static boolean isInitialized() {
        return io != null;
    }

    public static void initialize() {
        io = new JsonIO<>(HelpfulCommands.getServerWorldPath().resolve("data"), FILE_NAME, Warps.class);

        Warps data = io.getData();

        if (data == null) {
            io.setData(new Warps());
        } else {
            validate(data);
        }
    }

    private static void validate(@NotNull Warps data) {
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Map.Entry<String, WarpEntry> entry : data.warps.entrySet()) {
            String id = entry.getKey();
            WarpEntry warpEntry = entry.getValue();

            try {
                if (warpEntry == null) {
                    throw new IllegalArgumentException("Warp must not be null: " + id);
                }
                if (!names.add(warpEntry.getName())) {
                    throw new IllegalArgumentException("Duplicate warp name: " + warpEntry.getName());
                }

                warpEntry.toWarp();
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid warp entry '" + id + "' in " + io.getPath(), e);
            }
        }
    }

    public static @NotNull Warps read() {
        return Objects.requireNonNull(io.getData(), "Warp data is not initialized");
    }

    public static void markDirty() {
        io.markDirty();
    }

    public static void flush() {
        if (io != null) {
            io.flush();
        }
    }

    public static void shutdown() {
        io = null;
    }
}

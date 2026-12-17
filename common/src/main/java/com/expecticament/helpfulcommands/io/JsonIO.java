package com.expecticament.helpfulcommands.io;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.location.HcLocation;
import com.google.gson.*;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Handles reading and writing JSON files with an in-memory cache.
 *
 * <p>Data is loaded from disk on the first {@link #getData()} call and cached for subsequent access.
 * Changes are written to disk only when {@link #flush()} is called.</p>
 *
 * <p>Use {@link #setData(Object)} to replace the cached data or {@link #markDirty()} after modifying it directly.</p>
 *
 * @param <T> the type of data stored in the JSON file
 */
public final class JsonIO<T> {
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .registerTypeAdapter(HcLocation.class, new CodecTypeAdapter<>(HcLocation.CODEC))
            .create();

    private final Path path;
    private final Class<T> typeClass;

    private T data;
    private boolean dirty;

    /**
     * Creates a JSON file handler for the specified file.
     *
     * @param directory the directory containing the file
     * @param fileName  the file name without the {@code .json} extension
     * @param typeClass the class used to deserialize the data
     */
    public JsonIO(
            @NotNull Path directory,
            @NotNull String fileName,
            @NotNull Class<T> typeClass
    ) {
        this.path = directory.resolve(fileName + ".json");
        this.typeClass = typeClass;
    }

    /**
     * Returns the path to the JSON file.
     *
     * @return the file path
     */
    public @NotNull Path getPath() {
        return path;
    }

    /**
     * Returns the cached data, loading it from disk if necessary.
     *
     * <p>Modifications to the returned object must be followed by a {@link #markDirty()} call.</p>
     *
     * @return the cached data, or {@code null} if the file does not exist and no data is cached
     * @throws JsonSyntaxException if the file is empty, contains {@code null}, or cannot be deserialized
     * @throws UncheckedIOException if the file cannot be read
     */
    public @Nullable T getData() {
        if (data != null) {
            return data;
        }

        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            T loaded = GSON.fromJson(json, typeClass);

            if (loaded == null) {
                throw new JsonSyntaxException("Empty or null JSON file");
            }

            data = loaded;
            return data;
        } catch (NoSuchFileException e) {
            return null;
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read " + path, e);
        } catch (JsonParseException e) {
            throw new JsonSyntaxException("Failed to parse " + path, e);
        }
    }

    /**
     * Replaces the cached data and marks it as dirty.
     *
     * @param data the new data to cache
     * @throws NullPointerException if {@code data} is {@code null}
     */
    public void setData(@NotNull T data) {
        this.data = Objects.requireNonNull(data, "data must not be null");
        markDirty();
    }

    /**
     * Marks the cached data as dirty.
     */
    public void markDirty() {
        dirty = true;
    }

    /**
     * Writes the cached data to disk if it has been marked as dirty.
     *
     * <p>Does nothing if no data is cached or there are no pending changes.</p>
     *
     * @throws UncheckedIOException if the file cannot be written
     */
    public void flush() {
        if (data == null || !dirty) {
            return;
        }

        writeToDisk(data);
        dirty = false;
    }

    /**
     * Clears the in-memory cache and discards any unsaved changes.
     *
     * <p>The next {@link #getData()} call reloads the data from disk.</p>
     */
    public void clearCache() {
        data = null;
        dirty = false;
    }

    private void writeToDisk(@NotNull T value) {
        Path directory = path.getParent();
        Path temporary = null;

        try {
            Files.createDirectories(directory);

            temporary = Files.createTempFile(directory, path.getFileName().toString(), ".tmp");
            Files.writeString(temporary, GSON.toJson(value), StandardCharsets.UTF_8);

            Path backup = path.resolveSibling(path.getFileName() + ".bak");

            if (!Util.safeReplaceOrMoveFile(path, temporary, backup, false)) {
                throw new IOException("Failed to replace " + path);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save " + path, e);
        } finally {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException e) {
                    Constants.LOGGER.warn("Failed to delete temporary file {}", temporary, e);
                }
            }
        }
    }
}

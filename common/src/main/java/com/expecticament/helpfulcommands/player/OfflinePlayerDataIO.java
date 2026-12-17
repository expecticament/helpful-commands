package com.expecticament.helpfulcommands.player;

import com.expecticament.helpfulcommands.Constants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Util;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

/**
 * Reads and writes offline players' {@code .dat} files.
 */
public final class OfflinePlayerDataIO {
    private OfflinePlayerDataIO() {
        throw new AssertionError("This class cannot be instantiated");
    }

    /**
     * Reads an offline player's data.
     */
    public static @NotNull Optional<CompoundTag> read(
            @NotNull MinecraftServer server,
            @NotNull UUID uuid
    ) {
        PlayerList playerList = server.getPlayerList();
        if (playerList.getPlayer(uuid) != null) {
            Constants.LOGGER.error("Can't load data for online player {}", uuid);
            return Optional.empty();
        }

        try {
            return playerList.loadPlayerData(new NameAndId(uuid, "offline"));
        } catch (Exception e) {
            Constants.LOGGER.error("Failed to load offline player data for {}", uuid, e);
            return Optional.empty();
        }
    }

    /**
     * Writes an offline player's data.
     *
     * @return {@code true} if the file was written successfully, {@code false} otherwise
     */
    public static boolean write(
            @NotNull MinecraftServer server,
            @NotNull UUID uuid,
            @NotNull CompoundTag data
    ) {
        if (server.getPlayerList().getPlayer(uuid) != null) {
            Constants.LOGGER.error("Can't save data for online player {}", uuid);
            return false;
        }

        Path playerDir = server.getWorldPath(LevelResource.PLAYER_DATA_DIR);
        Path tmpFile = null;
        try {
            Files.createDirectories(playerDir);
            NbtUtils.addCurrentDataVersion(data);

            tmpFile = Files.createTempFile(playerDir, uuid + "-", ".dat");
            NbtIo.writeCompressed(data, tmpFile);

            Path realFile = playerDir.resolve(uuid + ".dat");
            Path oldFile = playerDir.resolve(uuid + ".dat_old");

            return Util.safeReplaceOrMoveFile(realFile, tmpFile, oldFile, false);
        } catch (IOException e) {
            Constants.LOGGER.error("Failed to save offline player data for {}", uuid, e);
            return false;
        } finally {
            if (tmpFile != null) {
                try {
                    Files.deleteIfExists(tmpFile);
                } catch (IOException ignored) {}
            }
        }
    }
}

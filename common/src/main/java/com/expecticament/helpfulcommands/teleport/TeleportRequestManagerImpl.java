package com.expecticament.helpfulcommands.teleport;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestManager;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.api.teleport.error.TeleportRequestError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.config.ConfigStore;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.*;

public final class TeleportRequestManagerImpl implements TeleportRequestManager {
    private static final int REQUEST_EXPIRATION_SECONDS = 60; // TODO: config

    private final Map<UUID, HcTeleportRequest> requests = new HashMap<>();

    @Override
    public @NotNull List<HcTeleportRequest> getRequests() {
        return requests.values().stream()
                .filter(request -> !request.isExpired())
                .toList();
    }

    @Override
    public @Nullable HcTeleportRequest getOutgoingRequest(@NotNull UUID sender) {
        HcTeleportRequest request = requests.get(sender);
        return request == null || request.isExpired() ? null : request;
    }

    @Override
    public @NotNull List<HcTeleportRequest> getIncomingRequests(@NotNull UUID recipient) {
        return requests.values().stream()
                .filter(request -> request.getRecipient().equals(recipient) && !request.isExpired())
                .toList();
    }

    @Override
    public @NotNull Result<HcTeleportRequest, TeleportRequestError> sendRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient,
            @NotNull TeleportRequestType type,
            @Nullable String comment
    ) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(TeleportRequestError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        HcTeleportRequest request;
        try {
            request = new HcTeleportRequest(
                    sender,
                    recipient,
                    type,
                    Instant.now().plusSeconds(REQUEST_EXPIRATION_SECONDS),
                    comment
            );
        } catch (IllegalArgumentException e) {
            return Result.failure(TeleportRequestError.INVALID_ARGUMENT, e.getMessage());
        }

        if (getOutgoingRequest(sender) != null) {
            return Result.failure(
                    TeleportRequestError.SENDER_HAS_PENDING_REQUEST,
                    "Sender already has a pending teleport request: " + sender
            );
        }

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer senderPlayer = server.getPlayerList().getPlayer(sender);
        if (senderPlayer == null) {
            return Result.failure(TeleportRequestError.SENDER_OFFLINE, "Sender is offline: " + sender);
        }
        if (!TeleportPermissions.canSend(senderPlayer.permissions(), type)) {
            return Result.failure(
                    TeleportRequestError.SENDER_CANNOT_SEND,
                    "Sender does not have permission to send teleport requests of type '"
                            + type + "': " + sender
            );
        }

        // TODO: Check sender cooldown

        ServerPlayer recipientPlayer = server.getPlayerList().getPlayer(recipient);
        if (recipientPlayer == null) {
            return Result.failure(TeleportRequestError.RECIPIENT_OFFLINE, "Recipient is offline: " + recipient);
        }

        if (!TeleportPermissions.canRespond(recipientPlayer.permissions())) {
            return Result.failure(
                    TeleportRequestError.RECIPIENT_CANNOT_RESPOND,
                    "Recipient does not have permission to respond to teleport requests: " + recipient
            );
        }

        // TODO: Check recipient preferences

        requests.put(sender, request);

        return Result.success(request);
    }

    @Override
    public @NotNull Result<HcTeleportRequest, TeleportRequestError> acceptRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient
    ) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(TeleportRequestError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        HcTeleportRequest request = getOutgoingRequest(sender);
        if (request == null || !request.getRecipient().equals(recipient)) {
            return Result.failure(TeleportRequestError.NOT_FOUND, "Teleport request not found");
        }

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer senderPlayer = server.getPlayerList().getPlayer(sender);
        if (senderPlayer == null) {
            requests.remove(sender);
            return Result.failure(TeleportRequestError.SENDER_OFFLINE, "Sender is offline: " + sender);
        }
        if (!TeleportPermissions.canSend(senderPlayer.permissions(), request.getType())) {
            return Result.failure(
                    TeleportRequestError.SENDER_CANNOT_SEND,
                    "Sender does not have permission to send teleport requests of type '"
                            + request.getType() + "': " + sender
            );
        }

        ServerPlayer recipientPlayer = server.getPlayerList().getPlayer(recipient);
        if (recipientPlayer == null) {
            requests.remove(sender);
            return Result.failure(TeleportRequestError.RECIPIENT_OFFLINE, "Recipient is offline: " + recipient);
        }

        if (!TeleportPermissions.canRespond(recipientPlayer.permissions())) {
            return Result.failure(
                    TeleportRequestError.RECIPIENT_CANNOT_RESPOND,
                    "Recipient does not have permission to respond to teleport requests: " + recipient
            );
        }

        boolean teleported = switch (request.getType()) {
            case TPA -> teleport(senderPlayer, recipientPlayer);
            case TPAHERE -> teleport(recipientPlayer, senderPlayer);
        };

        if (!teleported) {
            return Result.failure(TeleportRequestError.TELEPORT_FAILED, "Failed to teleport player");
        }

        requests.remove(sender, request);

        return Result.success(request);
    }

    @Override
    public @NotNull Result<HcTeleportRequest, TeleportRequestError> denyRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient
    ) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(TeleportRequestError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        HcTeleportRequest request = getOutgoingRequest(sender);
        if (request == null || !request.getRecipient().equals(recipient)) {
            return Result.failure(TeleportRequestError.NOT_FOUND, "Teleport request not found");
        }

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer recipientPlayer = server.getPlayerList().getPlayer(recipient);
        if (recipientPlayer == null) {
            requests.remove(sender);
            return Result.failure(TeleportRequestError.RECIPIENT_OFFLINE, "Recipient is offline: " + recipient);
        }

        if (!TeleportPermissions.canRespond(recipientPlayer.permissions())) {
            return Result.failure(
                    TeleportRequestError.RECIPIENT_CANNOT_RESPOND,
                    "Recipient does not have permission to respond to teleport requests: " + recipient
            );
        }

        requests.remove(sender);

        return Result.success(request);
    }

    @Override
    public @NotNull Result<HcTeleportRequest, TeleportRequestError> cancelRequest(@NotNull UUID sender) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(TeleportRequestError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        HcTeleportRequest request = requests.remove(sender);
        if (request == null || request.isExpired()) {
            return Result.failure(TeleportRequestError.NOT_FOUND, "Teleport request not found");
        }

        return Result.success(request);
    }

    public void removeExpiredRequests() {
        requests.values().removeIf(HcTeleportRequest::isExpired);
    }

    public void onPlayerLeave(@NotNull UUID uuid) {
        requests.values().removeIf(request ->
                request.getSender().equals(uuid) || request.getRecipient().equals(uuid)
        );
    }

    public void shutdown() {
        requests.clear();
    }

    private static boolean teleport(@NotNull ServerPlayer player, @NotNull ServerPlayer target) {
        return player.teleportTo(
                target.level(),
                target.getX(),
                target.getY(),
                target.getZ(),
                Set.of(),
                player.getYRot(),
                player.getXRot(),
                false
        );
    }
}
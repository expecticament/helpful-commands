package com.expecticament.helpfulcommands.teleport;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.event.teleport.*;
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
            @NotNull ServerPlayer sender,
            @NotNull ServerPlayer recipient,
            @NotNull TeleportRequestType type,
            @Nullable String comment
    ) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(TeleportRequestError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        int timeout = HelpfulCommands.api().getSettingManager().getValueOrDefault(HcSetting.TELEPORT_REQUEST_TIMEOUT);
        HcTeleportRequest request;
        try {
            request = new HcTeleportRequest(
                    sender,
                    recipient,
                    type,
                    Instant.now().plusSeconds(timeout),
                    comment
            );
        } catch (IllegalArgumentException e) {
            return Result.failure(TeleportRequestError.INVALID_ARGUMENT, e.getMessage());
        }

        HcTeleportRequest existing = requests.get(sender.getUUID());
        if (existing != null && existing.isExpired()) {
            cancel(existing, TeleportRequestCancellationReason.EXPIRED);
            existing = requests.get(sender.getUUID());
        }

        if (existing != null) {
            return Result.failure(
                    TeleportRequestError.SENDER_HAS_PENDING_REQUEST,
                    "Sender already has a pending teleport request: " + sender.getUUID()
            );
        }

        MinecraftServer server = HelpfulCommands.getServer();

        if (server.getPlayerList().getPlayer(sender.getUUID()) != sender) {
            return Result.failure(
                    TeleportRequestError.SENDER_OFFLINE, "Sender is offline: " + sender.getUUID()
            );
        }

        if (!TeleportPermissions.canSend(sender, type)) {
            return Result.failure(
                    TeleportRequestError.SENDER_CANNOT_SEND,
                    "Sender does not have permission to send teleport requests of type '"
                            + type + "': " + sender.getUUID()
            );
        }

        // TODO: Check sender cooldown

        if (server.getPlayerList().getPlayer(recipient.getUUID()) != recipient) {
            return Result.failure(
                    TeleportRequestError.RECIPIENT_OFFLINE, "Recipient is offline: " + recipient.getUUID()
            );
        }

        if (!TeleportPermissions.canRespond(recipient)) {
            return Result.failure(
                    TeleportRequestError.RECIPIENT_CANNOT_RESPOND,
                    "Recipient does not have permission to respond to teleport requests: " + recipient.getUUID()
            );
        }

        // TODO: Check recipient preferences

        requests.put(sender.getUUID(), request);

        HelpfulCommands.api().getEventBus().fire(new TeleportRequestSentEvent(request));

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
            cancel(request, TeleportRequestCancellationReason.SENDER_OFFLINE);
            return Result.failure(TeleportRequestError.SENDER_OFFLINE, "Sender is offline: " + sender);
        }

        ServerPlayer recipientPlayer = server.getPlayerList().getPlayer(recipient);
        if (recipientPlayer == null) {
            cancel(request, TeleportRequestCancellationReason.RECIPIENT_OFFLINE);
            return Result.failure(TeleportRequestError.RECIPIENT_OFFLINE, "Recipient is offline: " + recipient);
        }

        if (!TeleportPermissions.canRespond(recipientPlayer)) {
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

        HelpfulCommands.api().getEventBus().fire(new TeleportRequestAcceptedEvent(request));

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
            cancel(request, TeleportRequestCancellationReason.RECIPIENT_OFFLINE);
            return Result.failure(TeleportRequestError.RECIPIENT_OFFLINE, "Recipient is offline: " + recipient);
        }

        if (!TeleportPermissions.canRespond(recipientPlayer)) {
            return Result.failure(
                    TeleportRequestError.RECIPIENT_CANNOT_RESPOND,
                    "Recipient does not have permission to respond to teleport requests: " + recipient
            );
        }

        requests.remove(sender);

        HelpfulCommands.api().getEventBus().fire(new TeleportRequestDeniedEvent(request));

        return Result.success(request);
    }

    @Override
    public @NotNull Result<HcTeleportRequest, TeleportRequestError> cancelRequest(@NotNull UUID sender) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(
                    TeleportRequestError.NOT_INITIALIZED,
                    "Configuration is not initialized"
            );
        }

        HcTeleportRequest request = getOutgoingRequest(sender);
        if (request == null) {
            return Result.failure(TeleportRequestError.NOT_FOUND, "Teleport request not found");
        }

        cancel(request, TeleportRequestCancellationReason.CANCELED);

        return Result.success(request);
    }

    public void removeExpiredRequests() {
        List<HcTeleportRequest> expired = requests.values().stream()
                .filter(HcTeleportRequest::isExpired)
                .toList();

        for (HcTeleportRequest request : expired) {
            cancel(request, TeleportRequestCancellationReason.EXPIRED);
        }
    }

    public void onPlayerLeave(@NotNull UUID uuid) {
        List<HcTeleportRequest> affected = requests.values().stream()
                .filter(request ->
                        request.getSender().equals(uuid) || request.getRecipient().equals(uuid)
                )
                .toList();

        for (HcTeleportRequest request : affected) {
            if (request.isExpired()) {
                cancel(request, TeleportRequestCancellationReason.EXPIRED);
            } else if (request.getSender().equals(uuid)) {
                cancel(request, TeleportRequestCancellationReason.SENDER_OFFLINE);
            } else {
                cancel(request, TeleportRequestCancellationReason.RECIPIENT_OFFLINE);
            }
        }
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

    private void cancel(@NotNull HcTeleportRequest request, @NotNull TeleportRequestCancellationReason reason) {
        if (requests.remove(request.getSender(), request)) {
            HelpfulCommands.api().getEventBus().fire(new TeleportRequestCanceledEvent(request, reason));
        }
    }
}
package com.expecticament.helpfulcommands.api.teleport;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class HcTeleportRequest {
    private final UUID sender;
    private final UUID recipient;
    private final TeleportRequestType type;
    private final Instant expiresAt;
    private final String comment;

    public HcTeleportRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient,
            @NotNull TeleportRequestType type,
            @NotNull Instant expiresAt,
            @Nullable String comment
    ) {
        this.sender = Objects.requireNonNull(sender, "sender must not be null");
        this.recipient = Objects.requireNonNull(recipient, "recipient must not be null");
        if (sender.equals(recipient)) {
            throw new IllegalArgumentException("Sender and recipient must be different");
        }
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt must not be null");
        if (!expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException("Expiration time must be in the future");
        }
        this.comment = comment == null || comment.isBlank() ? "" : comment;
    }

    public HcTeleportRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient,
            @NotNull TeleportRequestType type,
            @NotNull Instant expiresAt
    ) {
        this(sender, recipient, type, expiresAt, "");
    }

    public @NotNull UUID getSender() {
        return sender;
    }

    public @NotNull UUID getRecipient() {
        return recipient;
    }

    public @NotNull TeleportRequestType getType() {
        return type;
    }

    public @NotNull Instant getExpiresAt() {
        return expiresAt;
    }

    public @NotNull String getComment() {
        return comment;
    }

    public boolean isExpired() {
        return !Instant.now().isBefore(expiresAt);
    }
}

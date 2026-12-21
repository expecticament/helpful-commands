package com.expecticament.helpfulcommands.api.teleport.error;

import com.expecticament.helpfulcommands.api.util.ResultError;

public enum TeleportRequestError implements ResultError {
    NOT_INITIALIZED,
    INVALID_ARGUMENT,
    NOT_FOUND,
    SENDER_OFFLINE,
    SENDER_HAS_PENDING_REQUEST,
    SENDER_CANNOT_SEND,
    RECIPIENT_OFFLINE,
    RECIPIENT_REQUESTS_RESTRICTED,
    RECIPIENT_CANNOT_RESPOND,
    COOLDOWN,
    TELEPORT_FAILED
}

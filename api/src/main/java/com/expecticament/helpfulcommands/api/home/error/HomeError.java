package com.expecticament.helpfulcommands.api.home.error;

import com.expecticament.helpfulcommands.api.util.ResultError;

public enum HomeError implements ResultError {
    NOT_INITIALIZED,
    PLAYER_DATA_UNAVAILABLE,
    PLAYER_DATA_SAVE_FAILED,
    INVALID_ARGUMENT,
    NOT_FOUND,
    ALREADY_EXISTS,
    SAME_NAME,
    LIMIT_REACHED
}

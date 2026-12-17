package com.expecticament.helpfulcommands.api.home;

import com.expecticament.helpfulcommands.api.util.ResultError;

public enum HomeError implements ResultError {
    INVALID_ARGUMENT,
    NOT_FOUND,
    ALREADY_EXISTS,
    SAME_NAME,
    LIMIT_REACHED
}

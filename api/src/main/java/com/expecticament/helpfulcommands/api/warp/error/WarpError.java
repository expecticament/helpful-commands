package com.expecticament.helpfulcommands.api.warp.error;

import com.expecticament.helpfulcommands.api.util.ResultError;

public enum WarpError implements ResultError {
    NOT_INITIALIZED,
    INVALID_ARGUMENT,
    NOT_FOUND,
    ALREADY_EXISTS,
    SAME_NAME
}

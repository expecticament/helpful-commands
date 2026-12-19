package com.expecticament.helpfulcommands.api.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class Result<T, E extends ResultError> {
    private final @Nullable T value;
    private final @Nullable E error;
    private final String message;

    private Result(
            @Nullable T value,
            @Nullable E error,
            @NotNull String message
    ) {
        this.value = value;
        this.error = error;
        this.message = message;
    }

    public static <T, E extends ResultError> @NotNull Result<T, E> success(
            @NotNull T value
    ) {
        return new Result<>(
                Objects.requireNonNull(value, "value must not be null"),
                null,
                ""
        );
    }

    public static <T, E extends ResultError> @NotNull Result<T, E> failure(
            @NotNull E error,
            @NotNull String message
    ) {
        Objects.requireNonNull(error, "error must not be null");
        Objects.requireNonNull(message, "message must not be null");

        if (message.isBlank()) {
            throw new IllegalArgumentException("Failure message must not be blank");
        }

        return new Result<>(null, error, message);
    }

    public boolean isSuccess() {
        return error == null;
    }

    public boolean hasError(@NotNull E error) {
        return Objects.requireNonNull(error, "error must not be null").equals(this.error);
    }

    public @NotNull T getValue() {
        if (value == null) {
            throw new IllegalStateException("Result is a failure: " + message);
        }

        return value;
    }

    public @NotNull E getError() {
        if (error == null) {
            throw new IllegalStateException("Result is a success");
        }

        return error;
    }

    public @NotNull String getMessage() {
        return message;
    }
}

package com.expecticament.helpfulcommands.api.util;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class Result<T, E extends ResultError> {
    private final boolean success;
    private final T value;
    private final E error;
    private final String message;

    private Result(
            boolean success,
            @Nullable T value,
            @Nullable E error,
            @NotNull String message
    ) {
        this.success = success;
        this.value = value;
        this.error = error;
        this.message = Objects.requireNonNull(message, "message");
    }

    public static <T, E extends ResultError> @NotNull Result<T, E> success() {
        return new Result<>(true, null, null, "");
    }

    public static <T, E extends ResultError> @NotNull Result<T, E> success(@NotNull T value) {
        return new Result<>(true, value, null, "");
    }

    public static <T, E extends ResultError> @NotNull Result<T, E> success(
            @NotNull T value,
            @NotNull String message
    ) {
        return new Result<>(true, value, null, message);
    }

    public static <T, E extends ResultError> @NotNull Result<T, E> failure(
            @NotNull E error,
            @NotNull String message
    ) {
        if (message.isBlank()) {
            throw new IllegalArgumentException("Failure message must not be blank");
        }
        return new Result<>(false, null, error, message);
    }

    /**
     * @return {@code true} if the operation completed successfully, {@code false} otherwise
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * @return the resulting value, or {@code null} if no value was produced or the operation failed
     */
    public @Nullable T getValue() {
        return value;
    }

    /**
     * @return the error if the operation failed, or {@code null} on success
     */
    public @Nullable E getError() {
        return error;
    }

    public @NotNull String getMessage() {
        return message;
    }
}

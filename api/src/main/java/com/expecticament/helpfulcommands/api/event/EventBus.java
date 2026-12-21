package com.expecticament.helpfulcommands.api.event;

import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public interface EventBus {
    <T> @NotNull Subscription subscribe(
            @NotNull Class<T> eventClass,
            @NotNull Consumer<T> listener
    );
}

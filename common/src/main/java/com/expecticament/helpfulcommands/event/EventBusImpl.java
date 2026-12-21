package com.expecticament.helpfulcommands.event;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.event.EventBus;
import com.expecticament.helpfulcommands.api.event.Subscription;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class EventBusImpl implements EventBus {
    private final Map<Class<?>, List<Consumer<Object>>> listeners = new ConcurrentHashMap<>();

    @Override
    public <T> @NotNull Subscription subscribe(@NotNull Class<T> eventClass, @NotNull Consumer<T> listener) {
        Objects.requireNonNull(eventClass, "eventClass must not be null");
        Objects.requireNonNull(listener, "listener must not be null");

        List<Consumer<Object>> registered = listeners.computeIfAbsent(
                eventClass,
                _ -> new CopyOnWriteArrayList<>()
        );

        Consumer<Object> consumer = event -> listener.accept(eventClass.cast(event));
        registered.add(consumer);

        return () -> registered.remove(consumer);
    }

    public void fire(@NotNull Object event) {
        List<Consumer<Object>> registered = listeners.get(event.getClass());
        if (registered == null) {
            return;
        }

        for (Consumer<Object> listener : registered) {
            try {
                listener.accept(event);
            } catch (RuntimeException e) {
                Constants.LOGGER.error("Failed to handle event '{}'", event.getClass().getName(), e);
            }
        }
    }
}

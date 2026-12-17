package com.expecticament.helpfulcommands.api;

import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class HelpfulCommandsAPIProvider {
    private static HelpfulCommandsAPI instance = null;
    private static final List<ApiLoadListener> loadListeners = new CopyOnWriteArrayList<>();

    private HelpfulCommandsAPIProvider() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull HelpfulCommandsAPI get() {
        if (instance == null) {
            throw new IllegalStateException("The Helpful Commands API is not loaded yet!");
        }
        return instance;
    }

    public static void registerLoadListener(ApiLoadListener listener) {
        if (instance != null) {
            listener.onApiLoaded(instance);
            return;
        }
        loadListeners.add(listener);
    }

    private static void register(HelpfulCommandsAPI api) {
        instance = api;

        for (ApiLoadListener listener : loadListeners) {
            listener.onApiLoaded(api);
        }

        loadListeners.clear();
    }

    private static void unregister() {
        instance = null;
    }
}

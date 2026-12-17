package com.expecticament.helpfulcommands.api;

import org.jetbrains.annotations.NotNull;

public interface ApiLoadListener {
    void onApiLoaded(@NotNull HelpfulCommandsAPI api);
}
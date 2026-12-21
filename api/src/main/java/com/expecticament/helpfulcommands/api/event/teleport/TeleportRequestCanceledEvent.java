package com.expecticament.helpfulcommands.api.event.teleport;

import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import org.jetbrains.annotations.NotNull;

public record TeleportRequestCanceledEvent(
        @NotNull HcTeleportRequest request,
        @NotNull TeleportRequestCancellationReason reason
) {}

package com.expecticament.helpfulcommands.api.teleport;

import com.expecticament.helpfulcommands.api.teleport.error.TeleportRequestError;
import com.expecticament.helpfulcommands.api.util.Result;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public interface TeleportRequestManager {
    @NotNull List<HcTeleportRequest> getRequests();

    @Nullable HcTeleportRequest getOutgoingRequest(@NotNull UUID sender);

    @NotNull List<HcTeleportRequest> getIncomingRequests(@NotNull UUID recipient);

    @NotNull Result<HcTeleportRequest, TeleportRequestError> sendRequest(
            @NotNull ServerPlayer sender,
            @NotNull ServerPlayer recipient,
            @NotNull TeleportRequestType type,
            @Nullable String comment
    );

    default @NotNull Result<HcTeleportRequest, TeleportRequestError> sendRequest(
            @NotNull ServerPlayer sender,
            @NotNull ServerPlayer recipient,
            @NotNull TeleportRequestType type
    ) {
        return sendRequest(sender, recipient, type, "");
    }

    @NotNull Result<HcTeleportRequest, TeleportRequestError> acceptRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient
    );

    @NotNull Result<HcTeleportRequest, TeleportRequestError> denyRequest(
            @NotNull UUID sender,
            @NotNull UUID recipient
    );

    @NotNull Result<HcTeleportRequest, TeleportRequestError> cancelRequest(
            @NotNull UUID sender
    );
}

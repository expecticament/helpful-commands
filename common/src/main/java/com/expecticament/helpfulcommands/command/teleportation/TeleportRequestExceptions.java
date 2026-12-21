package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import com.expecticament.helpfulcommands.api.teleport.error.TeleportRequestError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.util.DurationFormatUtil;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

final class TeleportRequestExceptions {
    private static final String PREFIX = Constants.MOD_ID + ".commands.teleport_request.error.";

    static final DynamicCommandExceptionType NOT_INITIALIZED = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage((CommandSourceStack) source, PREFIX + "not_initialized")
    );
    static final DynamicCommandExceptionType NOT_FOUND = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage((CommandSourceStack) source, PREFIX + "not_found")
    );
    static final DynamicCommandExceptionType OFFLINE = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage((CommandSourceStack) source, PREFIX + "offline")
    );
    static final DynamicCommandExceptionType SENDER_HAS_PENDING_REQUEST = new DynamicCommandExceptionType(
            source -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    PREFIX + "sender_has_pending_request"
            )
    );
    static final DynamicCommandExceptionType SENDER_CANNOT_SEND = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    PREFIX + "sender_cannot_send"
            )
    );
    static final Dynamic2CommandExceptionType RECIPIENT_REQUESTS_RESTRICTED = new Dynamic2CommandExceptionType(
            (source, player) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    PREFIX + "recipient_requests_restricted",
                    (Component) player
            )
    );
    static final Dynamic2CommandExceptionType RECIPIENT_CANNOT_RESPOND = new Dynamic2CommandExceptionType(
            (source, player) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    PREFIX + "recipient_cannot_respond",
                    (Component) player
            )
    );
    static final Dynamic2CommandExceptionType COOLDOWN = new Dynamic2CommandExceptionType(
            (source, timeLeft) -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    PREFIX + "cooldown",
                    (Component) timeLeft
            )
    );
    static final DynamicCommandExceptionType MULTIPLE = new DynamicCommandExceptionType(source ->
            CommandFeedback.errorMessage((CommandSourceStack) source, PREFIX + "multiple")
    );

    private TeleportRequestExceptions() {
        throw new AssertionError("This class cannot be instantiated");
    }

    static @NotNull HcTeleportRequest requireSuccess(
            @NotNull CommandSourceStack source,
            @NotNull Result<HcTeleportRequest, TeleportRequestError> result,
            @NotNull ServerPlayer recipient,
            long cooldown
    ) throws CommandSyntaxException {
        if (result.isSuccess()) {
            return result.getValue();
        }

        throw switch (result.getError()) {
            case NOT_INITIALIZED -> NOT_INITIALIZED.create(source);
            case INVALID_ARGUMENT -> BaseCommand.TARGET_MUST_BE_OTHER_PLAYER.create(source);
            case NOT_FOUND -> NOT_FOUND.create(source);
            case SENDER_OFFLINE, RECIPIENT_OFFLINE -> OFFLINE.create(source);
            case SENDER_HAS_PENDING_REQUEST -> SENDER_HAS_PENDING_REQUEST.create(source);
            case SENDER_CANNOT_SEND -> SENDER_CANNOT_SEND.create(source);
            case RECIPIENT_REQUESTS_RESTRICTED ->
                    RECIPIENT_REQUESTS_RESTRICTED.create(source, Components.player(source, recipient));
            case RECIPIENT_CANNOT_RESPOND ->
                    RECIPIENT_CANNOT_RESPOND.create(source, Components.player(source, recipient));
            case COOLDOWN -> COOLDOWN.create(source, Component
                    .literal(DurationFormatUtil.format(source, cooldown))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY)));
            case TELEPORT_FAILED -> BaseCommand.FAILED_TO_TELEPORT.create(source);
        };
    }
}

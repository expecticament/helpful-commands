package com.expecticament.helpfulcommands.teleport;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestAcceptedEvent;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestCanceledEvent;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestDeniedEvent;
import com.expecticament.helpfulcommands.api.event.teleport.TeleportRequestSentEvent;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.util.DurationFormatUtil;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

public final class TeleportRequestListener {
    private static final String PREFIX = Constants.MOD_ID + ".teleport_request.";

    private TeleportRequestListener() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static void onSent(@NotNull TeleportRequestSentEvent event) {
        HcTeleportRequest request = event.request();

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer sender = server.getPlayerList().getPlayer(request.getSender());
        ServerPlayer recipient = server.getPlayerList().getPlayer(request.getRecipient());
        if (sender == null || recipient == null) {
            return;
        }

        recipient.sendSystemMessage(incomingComponent(recipient.createCommandSourceStack(), sender, request));
    }

    public static void onAccepted(@NotNull TeleportRequestAcceptedEvent event) {
        HcTeleportRequest request = event.request();

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer sender = server.getPlayerList().getPlayer(request.getSender());
        ServerPlayer recipient = server.getPlayerList().getPlayer(request.getRecipient());
        if (sender == null || recipient == null) {
            return;
        }

        sender.sendSystemMessage(new ComponentBuilder(sender)
                .appendTranslatable(
                        PREFIX + "accepted",
                        Components.colorStyle(StyleColor.AFFECTED_POSITIVE),
                        Components.player(sender.createCommandSourceStack(), recipient)
                )
                .build());
    }

    public static void onDenied(@NotNull TeleportRequestDeniedEvent event) {
        HcTeleportRequest request = event.request();

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer sender = server.getPlayerList().getPlayer(request.getSender());
        ServerPlayer recipient = server.getPlayerList().getPlayer(request.getRecipient());
        if (sender == null || recipient == null) {
            return;
        }

        sender.sendSystemMessage(new ComponentBuilder(sender)
                .appendTranslatable(
                        PREFIX + "denied",
                        Components.colorStyle(StyleColor.AFFECTED_NEGATIVE),
                        Components.player(sender.createCommandSourceStack(), recipient)
                )
                .build());
    }

    public static void onCanceled(@NotNull TeleportRequestCanceledEvent event) {
        HcTeleportRequest request = event.request();

        MinecraftServer server = HelpfulCommands.getServer();
        ServerPlayer sender = server.getPlayerList().getPlayer(request.getSender());
        ServerPlayer recipient = server.getPlayerList().getPlayer(request.getRecipient());

        switch (event.reason()) {
            case CANCELED, SENDER_OFFLINE -> {
                if (recipient != null) {
                    recipient.sendSystemMessage(new ComponentBuilder(recipient)
                            .appendTranslatable(
                                    PREFIX + "canceled.recipient",
                                    Components.colorStyle(StyleColor.AFFECTED_NEUTRAL),
                                    Components.player(
                                            recipient.createCommandSourceStack(),
                                            sender,
                                            request.getSenderName()
                                    )
                            )
                            .build());
                }
            }
            case RECIPIENT_OFFLINE -> {
                if (sender != null) {
                    sender.sendSystemMessage(new ComponentBuilder(sender)
                            .appendTranslatable(
                                    PREFIX + "canceled.sender",
                                    Components.colorStyle(StyleColor.AFFECTED_NEUTRAL),
                                    Components.player(
                                            sender.createCommandSourceStack(),
                                            recipient,
                                            request.getRecipientName()
                                    )
                            )
                            .build());
                }
            }
            case EXPIRED -> {
                if (sender != null) {
                    sender.sendSystemMessage(new ComponentBuilder(sender)
                            .appendTranslatable(
                                    PREFIX + "expired.sender",
                                    Components.colorStyle(StyleColor.AFFECTED_NEUTRAL),
                                    Components.player(
                                            sender.createCommandSourceStack(),
                                            recipient,
                                            request.getRecipientName()
                                    )
                            )
                            .build());
                }
                if (recipient != null) {
                    recipient.sendSystemMessage(new ComponentBuilder(recipient)
                            .appendTranslatable(
                                    PREFIX + "expired.recipient",
                                    Components.colorStyle(StyleColor.AFFECTED_NEUTRAL),
                                    Components.player(
                                            recipient.createCommandSourceStack(),
                                            sender,
                                            request.getSenderName()
                                    )
                            )
                            .build());
                }
            }
        }
    }

    private static @NotNull Component incomingComponent(
            @NotNull CommandSourceStack recipientSource,
            @NotNull ServerPlayer sender,
            @NotNull HcTeleportRequest request
    ) {
        boolean isTpa = request.getType() == TeleportRequestType.TPA;
        Component player = Components.player(recipientSource, sender);
        Component you = new ComponentBuilder(recipientSource)
                .appendTranslatable(Constants.MOD_ID + ".common.you")
                .build();
        Component direction = new ComponentBuilder(recipientSource)
                .appendComponent(isTpa ? player : you)
                .appendWhitespace()
                .appendLiteral(
                        HelpfulCommands.api().getStyleManager().getSymbol(StyleSymbol.ARROW_RIGHT),
                        Components.colorStyle(StyleColor.PRIMARY)
                )
                .appendWhitespace()
                .appendComponent(isTpa ? you : player)
                .build();

        ComponentBuilder message = new ComponentBuilder(recipientSource)
                .appendComponent(Components.title(TranslationManager.translate(
                        recipientSource,
                        PREFIX + "title"))
                )
                .appendComponent(Components.intoBulletedListEntry(direction))
                .appendNewline();

        if (!request.getComment().isBlank()) {
            Component comment = new ComponentBuilder(recipientSource)
                    .appendTranslatable(
                            PREFIX + "comment",
                            Components.colorStyle(StyleColor.LIST_ENTRY),
                            Component.literal(request.getComment())
                    )
                    .build();
            message.appendComponent(Components.intoBulletedListEntry(comment)).appendNewline();
        }

        long remaining = request.getExpiresAt().toEpochMilli() - Instant.now().toEpochMilli();
        Component duration = Component
                .literal(DurationFormatUtil.format(recipientSource, remaining))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));
        Component expires = new ComponentBuilder(recipientSource)
                .appendTranslatable(PREFIX + "expires", Components.colorStyle(StyleColor.LIST_ENTRY), duration)
                .build();

        String senderName = sender.getPlainTextName();
        Component accept = Components.button(
                TranslationManager.translate(recipientSource, Constants.MOD_ID + ".common.accept"),
                StyleSymbol.CHECKMARK,
                new ClickEvent.RunCommand("/tpaccept " + senderName),
                null,
                StyleColor.ENABLED
        );
        Component deny = Components.button(
                TranslationManager.translate(recipientSource, Constants.MOD_ID + ".common.deny"),
                StyleSymbol.CROSS,
                new ClickEvent.RunCommand("/tpdeny " + senderName),
                null,
                StyleColor.DISABLED
        );

        return message
                .appendComponent(Components.intoBulletedListEntry(expires))
                .appendNewline()
                .appendNewline()
                .appendComponent(accept)
                .appendWhitespace()
                .appendComponent(deny)
                .build();
    }
}

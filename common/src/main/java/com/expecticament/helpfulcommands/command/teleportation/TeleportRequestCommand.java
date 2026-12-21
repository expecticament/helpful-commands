package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import com.expecticament.helpfulcommands.api.teleport.HcTeleportRequest;
import com.expecticament.helpfulcommands.api.teleport.TeleportRequestType;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.teleport.TeleportPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.util.DurationFormatUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

public final class TeleportRequestCommand extends BaseCommand {
    private static final String PREFIX = Constants.MOD_ID + ".commands.teleport_request.";
    private final TeleportRequestType type;

    public TeleportRequestCommand(@NotNull HcCommand command, @NotNull TeleportRequestType type) {
        super(command, type == TeleportRequestType.TPA ? TeleportPermissions.TPA : TeleportPermissions.TPAHERE);
        this.type = type;
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder.then(Commands.argument("player", EntityArgument.player())
                .executes(ctx -> execute(ctx, ""))
                .then(Commands.argument("comment", StringArgument.greedyString())
                        .executes(ctx -> execute(
                                ctx,
                                StringArgument.getString(ctx, "comment")
                        ))
                )
        );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String comment
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sender = requirePlayer(source);
        ServerPlayer recipient = EntityArgument.getPlayer(ctx, "player");
        HcTeleportRequest request = TeleportRequestExceptions.requireSuccess(
                source,
                HelpfulCommands.api().getTeleportRequestManager().sendRequest(
                        sender.getUUID(),
                        recipient.getUUID(),
                        type,
                        comment
                ),
                recipient,
                0 // TODO: read actual cooldown
        );

        recipient.sendSystemMessage(incomingComponent(recipient.createCommandSourceStack(), sender, request));
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands." + getHcCommand().getName() + ".self",
                Components.player(source, recipient)
        ), true);

        return Command.SINGLE_SUCCESS;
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
                .appendComponent(Components.title(TranslationManager.translate(recipientSource, PREFIX + "title")))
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

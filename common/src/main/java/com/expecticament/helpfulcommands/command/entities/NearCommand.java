package com.expecticament.helpfulcommands.command.entities;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.config.SettingManager;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class NearCommand extends BaseCommand {
    private static final PermissionRequirement NEAR =
            new PermissionRequirement("command.near", PermissionLevel.GAMEMASTERS);

    private static final int MAX_ENTRIES = 17;

    private record NearbyPlayer(@NotNull ServerPlayer player, double distance) { }

    public NearCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, NEAR);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(ctx, 0))
                .then(Commands.argument("range_cubic", IntegerArgument.integer(1))
                        .executes(ctx -> execute(
                                ctx, IntegerArgument.getInteger(ctx, "range_cubic")
                        ))
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int range
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = requirePlayer(source);

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        int limit = settingManager.getValueOrDefault(HcSetting.NEAR_RANGE_LIMIT, sourcePlayer.getUUID());
        if (range == 0) {
            range = Math.min(limit, HcSetting.NEAR_RANGE_LIMIT.getDefaultValue());
        } else if (range > limit) {
            throw CommandExceptions.RANGE_EXCEEDED.create(source, Component
                    .literal(Integer.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        Vec3 center = sourcePlayer.position();
        AABB aabb = new AABB(
                center.x - range, center.y - range, center.z - range,
                center.x + range, center.y + range, center.z + range
        );

        List<NearbyPlayer> nearbyPlayers = new ArrayList<>();
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            if (player == sourcePlayer || player.level() != sourcePlayer.level()) {
                continue;
            }
            if (!aabb.contains(player.position())) {
                continue;
            }

            nearbyPlayers.add(new NearbyPlayer(player, Math.sqrt(player.distanceToSqr(sourcePlayer))));
        }
        nearbyPlayers.sort(Comparator.comparingDouble(NearbyPlayer::distance));

        if (nearbyPlayers.isEmpty()) {
            throw EntityArgument.NO_PLAYERS_FOUND.create();
        }

        Component countComponent = Component
                .literal(String.valueOf(nearbyPlayers.size()))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));
        Component rangeComponent = Component
                .literal(String.valueOf(range))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));
        Component title = CommandFeedback.successMessageSingularOrPlural(
                source,
                getBaseTranslationKey(),
                nearbyPlayers.size(),
                countComponent,
                rangeComponent
        );
        ComponentBuilder entries = new ComponentBuilder(source);

        int count = 1;
        int max = MAX_ENTRIES + 1;
        MutableComponent moreHoverComponent = Component.empty();
        for (NearbyPlayer entry : nearbyPlayers) {
            Component playerComponent = Components.player(source, entry.player());
            Component distanceComponent = Component.literal(String.valueOf(Math.round(entry.distance())));
            Component entryComponent = Components.intoBulletedListEntry(
                    new ComponentBuilder(source)
                            .appendTranslatable(
                                    getBaseTranslationKey() + ".entry",
                                    playerComponent,
                                    distanceComponent
                            )
                            .build()
            );

            if (count >= max) {
                if (count > max) {
                    moreHoverComponent.append("\n");
                }

                moreHoverComponent.append(entryComponent);
            } else {
                entries
                        .appendNewline()
                        .appendComponent(entryComponent);
            }

            count++;
        }

        if (nearbyPlayers.size() > MAX_ENTRIES) {
            Style style = Components
                    .colorStyle(StyleColor.SECONDARY)
                    .withUnderlined(true)
                    .withHoverEvent(new HoverEvent.ShowText(moreHoverComponent));
            entries
                    .appendNewline()
                    .appendTranslatable(
                            getBaseTranslationKey() + ".more",
                            style,
                            Component.literal(String.valueOf(nearbyPlayers.size() - MAX_ENTRIES)).withStyle(style)
                    );
        }

        Component message = Component.empty()
                .append("\n")
                .append(title)
                .append(entries.build());

        source.sendSuccess(() -> message, false);

        return nearbyPlayers.size();
    }
}

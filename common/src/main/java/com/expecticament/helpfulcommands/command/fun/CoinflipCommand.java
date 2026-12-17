package com.expecticament.helpfulcommands.command.fun;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.util.SoundUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CoinflipCommand extends BaseCommand {
    private static final PermissionCheck COINFLIP = HcPermissions.require(
            "command.coinflip",
            PermissionLevel.ALL
    );

    public CoinflipCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, COINFLIP);
    }

    private enum CoinSide {
        HEADS,
        TAILS;

        public static @NotNull CoinSide randomSide(RandomSource random) {
            return values()[random.nextInt(values().length)];
        }
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.literal("heads")
                        .executes(ctx -> execute(ctx, CoinSide.HEADS))
                )
                .then(Commands.literal("tails")
                        .executes(ctx -> execute(ctx, CoinSide.TAILS))
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull CoinSide guessedCoinSide
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = requirePlayer(source);

        CoinSide landedCoinSide = CoinSide.randomSide(sourcePlayer.getRandom());
        boolean won = guessedCoinSide == landedCoinSide;

        List<ServerPlayer> playerList = new ArrayList<>(source.getServer().getPlayerList().getPlayers());

        Component sourcePlayerComponent = Components.player(source, sourcePlayer);

        for (ServerPlayer player : playerList) {
            Component guessedSideComponent = new ComponentBuilder(source)
                    .appendTranslatable(
                            Constants.MOD_ID
                                    + ".commands.coinflip."
                                    + guessedCoinSide.name().toLowerCase(Locale.ROOT),
                            Components.colorStyle(StyleColor.PRIMARY)
                    )
                    .build();
            Component landedSideComponent = new ComponentBuilder(source)
                    .appendTranslatable(
                            Constants.MOD_ID
                                    + ".commands.coinflip."
                                    + landedCoinSide.name().toLowerCase(Locale.ROOT),
                            Components.colorStyle(StyleColor.PRIMARY)
                    )
                    .build();
            Component resultComponent = new ComponentBuilder(source)
                    .appendTranslatable(
                            Constants.MOD_ID + ".commands.coinflip." + (won ? "won" : "lost"),
                            Components.colorStyle(won ? StyleColor.AFFECTED_POSITIVE : StyleColor.AFFECTED_NEGATIVE)
                    )
                    .build();

            ComponentBuilder message = new ComponentBuilder(player)
                    .appendTranslatable(
                            Constants.MOD_ID + ".commands.coinflip",
                            landedSideComponent,
                            sourcePlayerComponent,
                            guessedSideComponent,
                            resultComponent
                    );
            if (won) {
                message.appendLiteral("!");
            }

            player.sendSystemMessage(message.build());
        }

        SoundUtil.playSound(
                sourcePlayer,
                won ? SoundEvents.PLAYER_LEVELUP : SoundEvents.WANDERING_TRADER_NO,
                0.5f,
                1);

        return Command.SINGLE_SUCCESS;
    }
}

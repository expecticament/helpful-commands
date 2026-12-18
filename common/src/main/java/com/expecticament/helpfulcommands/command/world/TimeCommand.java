package com.expecticament.helpfulcommands.command.world;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.ComponentBuilder;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.clock.ServerClockManager;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.NotNull;

public final class TimeCommand extends BaseCommand {
    private final int time;

    public TimeCommand(@NotNull HcCommand hcCommand, int time) {
        this.time = time;
        super(hcCommand, HcPermissions.require("command." + hcCommand.getName(), PermissionLevel.GAMEMASTERS));
    }

    private static final DynamicCommandExceptionType ERROR_NO_DEFAULT_CLOCK = new DynamicCommandExceptionType(
            (dimension) -> Component.translatableEscape("commands.time.no_default_clock", dimension)
    );

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder.executes(this::execute);
    }

    private int execute(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        MinecraftServer server = source.getServer();
        ServerClockManager clockManager = source.getServer().clockManager();
        ServerLevel level = source.getLevel();
        Holder<WorldClock> clock = getDefaultClock(level.dimensionTypeRegistration());

        long currentTotal = clockManager.getInstance(clock).totalTicks();
        long currentTimeOfDay = currentTotal % 24000L;
        long ticksToAdd = time - currentTimeOfDay;
        if (ticksToAdd <= 0) {
            ticksToAdd += 24000L;
        }

        clockManager.setTotalTicks(clock, currentTotal + ticksToAdd);
        server.forceGameTimeSynchronization();

        long ticks = clockManager.getInstance(clock).totalTicks();
        Component hover = CommandFeedback.singularOrPlural(
                source,
                Constants.MOD_ID + ".commands.time.tick",
                ticks,
                Component.literal(String.valueOf(ticks))
        );
        Component timeComponent = new ComponentBuilder(source)
                .appendTranslatable(
                        Constants.MOD_ID + ".commands.time." + time,
                        Components.colorStyle(StyleColor.PRIMARY).withHoverEvent(new HoverEvent.ShowText(hover))
                )
                .build();

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.time",
                Component
                        .literal(level.dimension().identifier().toString())
                        .setStyle(Components.colorStyle(StyleColor.PRIMARY)),
                timeComponent
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private static Holder<WorldClock> getDefaultClock(
            @NotNull Holder<DimensionType> dimensionType
    ) throws CommandSyntaxException {
        return dimensionType
                .value()
                .defaultClock()
                .orElseThrow(() -> ERROR_NO_DEFAULT_CLOCK.create(dimensionType.getRegisteredName()));
    }
}

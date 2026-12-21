package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class DimensionCommand extends BaseCommand {
    private static final PermissionCheck DIMENSION = HcPermissions.require(
            "command.dimension",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck DIMENSION_OTHERS = HcPermissions.require(
            "command.dimension.others",
            PermissionLevel.GAMEMASTERS
    );

    private enum Result {
        SUCCESS,
        ALREADY_THERE,
        FAILED
    }

    public DimensionCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, DIMENSION);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.argument("dimension", DimensionArgument.dimension())
                        .executes(ctx -> execute(
                                ctx,
                                DimensionArgument.getDimension(ctx, "dimension"),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.entities())
                                .requires(Commands.hasPermission(DIMENSION_OTHERS))
                                .executes(ctx -> execute(
                                        ctx,
                                        DimensionArgument.getDimension(ctx, "dimension"),
                                        EntityArgument.getEntities(ctx, "targets")
                                ))
                        )
                );
    }

    private static int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull ServerLevel level,
            @NotNull Collection<? extends Entity> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();

        CommandFeedback<Entity, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                Constants.MOD_ID + ".commands.dimension",
                StyleColor.AFFECTED_NEUTRAL
        );

        boolean failed = false;

        for (Entity target : targets) {
            switch (switchDimension(target, level)) {
                case SUCCESS -> {
                    if (target instanceof ServerPlayer player) {
                        feedback.track(
                                target,
                                Components.dimension(player.createCommandSourceStack(), level.dimension())
                        );
                    } else {
                        feedback.trackSilently(target);
                    }
                }
                case FAILED -> failed = true;
                case ALREADY_THERE -> {}
            }
        }

        if (feedback.isEmpty()) {
            if (failed) {
                throw FAILED_TO_TELEPORT.create(source);
            }

            return 0;
        }

        Component dimension = Components.dimension(source, level.dimension());
        Entity target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.entity(source, target), dimension)
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), dimension);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static @NotNull Result switchDimension(
            @NotNull Entity entity,
            @NotNull ServerLevel level
    ) {
        if (entity.level() == level) {
            return Result.ALREADY_THERE;
        }

        Vec3 pos = entity.position();
        boolean teleported = entity.teleportTo(
                level,
                pos.x(),
                pos.y(),
                pos.z(),
                Set.of(),
                entity.getYRot(),
                entity.getXRot(),
                false
        );

        return teleported ? Result.SUCCESS : Result.FAILED;
    }
}

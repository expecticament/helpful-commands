package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JumpCommand extends BaseCommand {
    private static final PermissionCheck JUMP = HcPermissions.require("command.jump", PermissionLevel.GAMEMASTERS);

    public JumpCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, JUMP);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(ctx -> execute(ctx, null, true))
                .then(Commands.argument("distance", DoubleArgument.doubleArg(0.1))
                        .executes(ctx -> execute(
                                ctx,
                                DoubleArgument.getDouble(ctx, "distance"),
                                false
                        ))
                        .then(Commands.argument("check_blocks", BooleanArgument.bool())
                                .executes(ctx -> execute(
                                        ctx,
                                        DoubleArgument.getDouble(ctx, "distance"),
                                        BooleanArgument.getBool(ctx, "check_blocks")
                                ))
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @Nullable Double distance,
            boolean checkBlocks
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);

        double maxDistance = 256; // TODO: config / permission meta
        double usedDistance = distance == null ? maxDistance : distance;
        if (usedDistance > maxDistance) {
            throw CommandExceptions.RANGE_EXCEEDED.create(source, Component
                    .literal(Double.toString(maxDistance))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 endPos = eyePos.add(look.scale(usedDistance));

        Vec3 targetPos;
        if (checkBlocks) {
            HitResult hit = player.level().clip(new ClipContext(
                    eyePos,
                    endPos,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player)
            );
            targetPos = hit.getType() != HitResult.Type.MISS ? hit.getLocation() : endPos;
        } else {
            targetPos = endPos;
        }

        Vec3 safePos = targetPos.subtract(look.scale(0.5));
        player.teleportTo(safePos.x, safePos.y, safePos.z);

        Component location = Components.location(source, safePos, player.level().dimension());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey(),
                location
        ), true);

        return Command.SINGLE_SUCCESS;
    }
}

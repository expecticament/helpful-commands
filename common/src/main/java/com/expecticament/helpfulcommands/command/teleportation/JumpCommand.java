package com.expecticament.helpfulcommands.command.teleportation;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.config.SettingManager;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class JumpCommand extends BaseCommand {
    private static final PermissionRequirement JUMP =
            new PermissionRequirement("command.jump", PermissionLevel.GAMEMASTERS);

    private static final Dynamic2CommandExceptionType DISTANCE_EXCEEDED =
            CommandExceptions.withComponent(Constants.MOD_ID + ".commands.jump.error.distance_exceeded");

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
        ServerPlayer sourcePlayer = requirePlayer(source);

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        double limit = settingManager.getValueOrDefault(HcSetting.JUMP_DISTANCE_LIMIT, sourcePlayer.getUUID());
        if (distance == null) {
            distance = Math.min(limit, HcSetting.JUMP_DISTANCE_LIMIT.getDefaultValue());
        } else if (distance > limit) {
            throw DISTANCE_EXCEEDED.create(source, Component
                    .literal(Double.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        Vec3 eyePos = sourcePlayer.getEyePosition();
        Vec3 look = sourcePlayer.getLookAngle();
        Vec3 endPos = eyePos.add(look.scale(distance));

        Vec3 targetPos = endPos;
        if (checkBlocks) {
            HitResult hit = sourcePlayer.level().clip(new ClipContext(
                    eyePos,
                    endPos,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    sourcePlayer
            ));

            if (hit.getType() == HitResult.Type.BLOCK) {
                targetPos = hit.getLocation().subtract(look.scale(0.5));
            }
        }

        sourcePlayer.teleportTo(targetPos.x, targetPos.y, targetPos.z);

        Component location = Components.location(source, targetPos, sourcePlayer.level().dimension());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey(),
                location
        ), true);

        return Command.SINGLE_SUCCESS;
    }
}

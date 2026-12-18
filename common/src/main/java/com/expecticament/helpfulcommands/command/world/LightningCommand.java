package com.expecticament.helpfulcommands.command.world;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
import com.expecticament.helpfulcommands.text.Components;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class LightningCommand extends BaseCommand {
    private static final PermissionCheck LIGHTNING = HcPermissions.require(
            "command.lightning",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck LIGHTNING_POSITION = HcPermissions.require(
            "command.lightning.position",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck LIGHTNING_ENTITY = HcPermissions.require(
            "command.lightning.entity",
            PermissionLevel.GAMEMASTERS
    );

    public LightningCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, LIGHTNING);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(Commands.argument("position", Vec3Argument.vec3())
                        .requires(Commands.hasPermission(LIGHTNING_POSITION))
                        .executes(ctx -> execute(
                                ctx,
                                Vec3Argument.getVec3(ctx, "position"))
                        )
                )
                .then(Commands.argument("target", EntityArgument.entity())
                        .requires(Commands.hasPermission(LIGHTNING_ENTITY))
                        .executes(ctx -> execute(
                                ctx,
                                EntityArgument.getEntity(ctx, "target").position())
                        )
                );
    }

    private static int execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Vec3 position) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();

        LightningBolt lightningBolt = new LightningBolt(EntityTypes.LIGHTNING_BOLT, level);
        lightningBolt.setPos(position.x(), position.y(), position.z());
        level.addFreshEntity(lightningBolt);

        Component location = Components.location(source, position, level.dimension());
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.lightning",
                location
        ), true);

        return Command.SINGLE_SUCCESS;
    }
}

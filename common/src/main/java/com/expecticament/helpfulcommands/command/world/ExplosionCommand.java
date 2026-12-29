package com.expecticament.helpfulcommands.command.world;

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
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class ExplosionCommand extends BaseCommand {
    private static final PermissionRequirement EXPLOSION =
            new PermissionRequirement("command.explosion", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement EXPLOSION_POSITION =
            new PermissionRequirement("command.explosion.position", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement EXPLOSION_ENTITY =
            new PermissionRequirement("command.explosion.entity", PermissionLevel.GAMEMASTERS);

    public ExplosionCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, EXPLOSION);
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
                        .requires(EXPLOSION_POSITION.asPredicate())
                        .then(Commands.argument("power", IntegerArgument.integer(1))
                                .executes(ctx -> execute(
                                        ctx,
                                        Vec3Argument.getVec3(ctx, "position"),
                                        IntegerArgument.getInteger(ctx, "power"),
                                        true
                                ))
                                .then(Commands.argument("destroy_blocks", BooleanArgument.bool())
                                        .executes(ctx -> execute(
                                                ctx,
                                                Vec3Argument.getVec3(ctx, "position"),
                                                IntegerArgument.getInteger(ctx, "power"),
                                                BooleanArgument.getBool(ctx, "destroy_blocks")
                                        ))
                                )
                        )
                )
                .then(Commands.argument("target", EntityArgument.entity())
                        .requires(EXPLOSION_ENTITY.asPredicate())
                        .then(Commands.argument("power", IntegerArgument.integer(1))
                                .executes(ctx -> execute(
                                        ctx,
                                        EntityArgument.getEntity(ctx, "target").position(),
                                        IntegerArgument.getInteger(ctx, "power"),
                                        true
                                ))
                                .then(Commands.argument("destroy_blocks", BooleanArgument.bool())
                                        .executes(ctx -> execute(
                                                ctx,
                                                EntityArgument.getEntity(ctx, "target").position(),
                                                IntegerArgument.getInteger(ctx, "power"),
                                                BooleanArgument.getBool(ctx, "destroy_blocks")
                                        ))
                                )
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Vec3 position,
            int power,
            boolean destroyBlocks
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        int limit = sourcePlayer == null
                ? settingManager.getValueOrDefault(HcSetting.EXPLOSION_POWER_LIMIT)
                : settingManager.getValueOrDefault(HcSetting.EXPLOSION_POWER_LIMIT, sourcePlayer.getUUID());
        if (power > limit) {
            throw CommandExceptions.POWER_EXCEEDED.create(source, Component
                    .literal(Integer.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        ServerLevel level = source.getLevel();
        level.explode(null,
                position.x(),
                position.y(),
                position.z(),
                power,
                destroyBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE
        );

        Component location = Components.location(source, position, level.dimension());

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey(),
                location
        ), true);

        return Command.SINGLE_SUCCESS;
    }
}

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
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class FireballCommand extends BaseCommand {
    private static final PermissionRequirement FIREBALL =
            new PermissionRequirement("command.fireball", PermissionLevel.GAMEMASTERS);

    public FireballCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, FIREBALL);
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
                .then(Commands.argument("power", IntegerArgument.integer(1))
                        .executes(ctx -> execute(
                                ctx,
                                IntegerArgument.getInteger(ctx, "power")
                        ))
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            int power
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = requirePlayer(source);

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        int limit = settingManager.getValueOrDefault(HcSetting.FIREBALL_POWER_LIMIT, sourcePlayer.getUUID());
        if (power == 0) {
            power = Math.min(limit, HcSetting.FIREBALL_POWER_LIMIT.getDefaultValue());
        } else if (power > limit) {
            throw CommandExceptions.POWER_EXCEEDED.create(source, Component
                    .literal(Integer.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        ServerLevel level = sourcePlayer.level();
        Vec3 viewVector = sourcePlayer.getViewVector(1).normalize();
        Vec3 spawnPos = sourcePlayer.position().add(viewVector.scale(2));

        LargeFireball fireball = new LargeFireball(level, sourcePlayer, viewVector, power);
        fireball.snapTo(spawnPos.x, spawnPos.y + 1.5, spawnPos.z, sourcePlayer.getYRot(), sourcePlayer.getXRot());
        level.addFreshEntity(fireball);

        source.sendSuccess(() -> CommandFeedback.successMessage(source, getBaseTranslationKey()), true);

        return Command.SINGLE_SUCCESS;
    }
}

package com.expecticament.helpfulcommands.command.abilities;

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
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DoubleArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Abilities;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

public final class SpeedCommand extends BaseCommand {
    private static final PermissionRequirement SPEED =
            new PermissionRequirement("command.speed", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPEED_FLY =
            new PermissionRequirement("command.speed.fly", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPEED_FLY_OTHERS =
            new PermissionRequirement("command.speed.fly.others", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPEED_WALK =
            new PermissionRequirement("command.speed.walk", PermissionLevel.GAMEMASTERS);

    private static final PermissionRequirement SPEED_WALK_OTHERS =
            new PermissionRequirement("command.speed.walk.others", PermissionLevel.GAMEMASTERS);

    private static abstract class SpeedType {
        private final String key;
        private final PermissionRequirement permission, othersPermission;
        private final float defaultSpeed;

        public SpeedType(
                @NotNull String key,
                @NotNull PermissionRequirement permission,
                @NotNull PermissionRequirement othersPermission,
                float defaultSpeed
        ) {
            this.key = key;
            this.permission = permission;
            this.othersPermission = othersPermission;
            this.defaultSpeed = defaultSpeed;
        }

        public @NotNull String getKey() {
            return key;
        }

        public @NotNull PermissionRequirement getPermission() {
            return permission;
        }

        public @NotNull PermissionRequirement getOthersPermission() {
            return othersPermission;
        }

        public float getDefaultSpeed() {
            return defaultSpeed;
        }

        public abstract void setSpeed(@NotNull Abilities abilities, float value);

        public abstract float getSpeed(@NotNull Abilities abilities);
    }

    private static final class FlySpeedType extends SpeedType {
        FlySpeedType() {
            super("fly", SPEED_FLY, SPEED_FLY_OTHERS, new Abilities().getFlyingSpeed());
        }

        @Override
        public float getSpeed(@NotNull Abilities abilities) {
            return abilities.getFlyingSpeed();
        }

        @Override
        public void setSpeed(@NotNull Abilities abilities, float value) {
            abilities.setFlyingSpeed(value);
        }
    }

    private static final class WalkSpeedType extends SpeedType {
        WalkSpeedType() {
            super("walk", SPEED_WALK, SPEED_WALK_OTHERS, new Abilities().getWalkingSpeed());
        }

        @Override
        public float getSpeed(@NotNull Abilities abilities) {
            return abilities.getWalkingSpeed();
        }

        @Override
        public void setSpeed(@NotNull Abilities abilities, float value) {
            abilities.setWalkingSpeed(value);
        }
    }

    private final SpeedType FLY;
    private final SpeedType WALK;

    public SpeedCommand(@NotNull HcCommand hcCommand) {
        FLY = new FlySpeedType();
        WALK = new WalkSpeedType();
        super(hcCommand, SPEED);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .then(speedTypeBranch(FLY))
                .then(speedTypeBranch(WALK));
    }

    private @NotNull LiteralArgumentBuilder<CommandSourceStack> speedTypeBranch(@NotNull SpeedType type) {
        return Commands.literal(type.key)
                .requires(type.getPermission().asPredicate())
                .then(Commands.argument("multiplier", DoubleArgument.doubleArg(0))
                        .executes(ctx -> execute(
                                ctx,
                                type,
                                DoubleArgument.getDouble(ctx, "multiplier"),
                                List.of(requirePlayer(ctx.getSource()))
                        ))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .requires(type.getOthersPermission().asPredicate())
                                .executes(ctx -> execute(
                                        ctx,
                                        type,
                                        DoubleArgument.getDouble(ctx, "multiplier"),
                                        EntityArgument.getPlayers(ctx, "targets")
                                ))
                        )
                );
    }

    private int execute(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull SpeedType type,
            double multiplier,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        SettingManager settingManager = HelpfulCommands.api().getSettingManager();
        double limit = sourcePlayer == null
                ? settingManager.getValueOrDefault(HcSetting.SPEED_MULTIPLIER_LIMIT)
                : settingManager.getValueOrDefault(HcSetting.SPEED_MULTIPLIER_LIMIT, sourcePlayer.getUUID());
        if (multiplier > limit) {
            throw CommandExceptions.MULTIPLIER_EXCEEDED.create(source, Component
                    .literal(Double.toString(limit))
                    .setStyle(Components.colorStyle(StyleColor.PRIMARY))
            );
        }

        Component multiplierComponent = Component
                .literal(String.valueOf(multiplier))
                .setStyle(Components.colorStyle(StyleColor.PRIMARY));

        CommandFeedback<ServerPlayer, CommandFeedback.EntityGroup> feedback = CommandFeedback.entities(
                source,
                getBaseTranslationKey() + "." + type.getKey(),
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            if (setSpeed(target, type, multiplier)) {
                feedback.track(target, multiplierComponent);
            }
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        ServerPlayer target = feedback.getOnlyEntry();
        Component message = target != null
                ? feedback.singleSuccessMessage(Components.player(source, target), multiplierComponent)
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.ENTITIES), multiplierComponent);

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static boolean setSpeed(@NotNull ServerPlayer player, @NotNull SpeedType type, double multiplier) {
        Abilities abilities = player.getAbilities();
        float target = (float) (type.getDefaultSpeed() * multiplier);
        if (type.getSpeed(abilities) == target) {
            return false;
        }

        type.setSpeed(abilities, target);
        if (type instanceof WalkSpeedType) {
            AttributeInstance movement = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (movement != null) {
                movement.setBaseValue(target);
            }
        }

        player.onUpdateAbilities();

        return true;
    }
}

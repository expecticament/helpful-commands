package com.expecticament.helpfulcommands.command.entities;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.Components;
import com.expecticament.helpfulcommands.text.Feedback;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.FloatArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class DmgCommand extends BaseCommand {
    private static final PermissionCheck DMG = HcPermissions.require("command.dmg", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck DMG_AT = HcPermissions.require("command.dmg.at", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck DMG_BY = HcPermissions.require("command.dmg.by", PermissionLevel.GAMEMASTERS);
    private static final PermissionCheck DMG_BY_FROM = HcPermissions.require("command.dmg.by.from", PermissionLevel.GAMEMASTERS);

    private static final SimpleCommandExceptionType ERROR_INVULNERABLE = new SimpleCommandExceptionType(Component.translatable("commands.damage.invulnerable"));

    public DmgCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, DMG);
    }

    @Override
    protected void buildTree(@NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder, @NotNull CommandDispatcher<CommandSourceStack> dispatcher, @NotNull CommandBuildContext buildContext, @NotNull Commands.CommandSelection commandSelection) {
        argumentBuilder
                .then(Commands.argument("targets", EntityArgument.entities())
                        .then(Commands.argument("amount", FloatArgument.floatArg(0f))
                                .executes(ctx -> execute(ctx, EntityArgument.getEntities(ctx, "targets"), FloatArgument.getFloat(ctx, "amount"), ctx.getSource().getLevel().damageSources().generic()))
                                .then(Commands.argument("damage_type", ResourceArgument.resource(Registries.DAMAGE_TYPE))
                                        .executes(ctx -> execute(ctx, EntityArgument.getEntities(ctx, "targets"), FloatArgument.getFloat(ctx, "amount"), new DamageSource(ResourceArgument.getResource(ctx, "damage_type", Registries.DAMAGE_TYPE))))
                                        .then(Commands.literal("at")
                                                .requires(Commands.hasPermission(DMG_AT))
                                                .then(Commands.argument("location", Vec3Argument.vec3())
                                                        .executes(ctx -> execute(ctx, EntityArgument.getEntities(ctx, "targets"), FloatArgument.getFloat(ctx, "amount"), new DamageSource(ResourceArgument.getResource(ctx, "damage_type", Registries.DAMAGE_TYPE), Vec3Argument.getVec3(ctx, "location")))))
                                        )
                                        .then(Commands.literal("by")
                                                .requires(Commands.hasPermission(DMG_BY))
                                                .then(Commands.argument("entity", EntityArgument.entity())
                                                        .executes(ctx -> execute(ctx, EntityArgument.getEntities(ctx, "targets"), FloatArgument.getFloat(ctx, "amount"), new DamageSource(ResourceArgument.getResource(ctx, "damage_type", Registries.DAMAGE_TYPE), EntityArgument.getEntity(ctx, "entity"))))
                                                        .then(Commands.literal("from")
                                                                .requires(Commands.hasPermission(DMG_BY_FROM))
                                                                .then(Commands.argument("cause", EntityArgument.entity())
                                                                        .executes(ctx -> execute(ctx, EntityArgument.getEntities(ctx, "targets"), FloatArgument.getFloat(ctx, "amount"), new DamageSource(ResourceArgument.getResource(ctx, "damage_type", Registries.DAMAGE_TYPE), EntityArgument.getEntity(ctx, "entity"), EntityArgument.getEntity(ctx, "cause"))))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                );
    }

    private static int execute(@NotNull CommandContext<CommandSourceStack> ctx, @NotNull Collection<? extends Entity> targets, float amount, @NotNull DamageSource damageSource) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();

        Component amountText = Component.literal(String.valueOf(amount)).setStyle(Components.colorStyle(StyleColor.PRIMARY));

        if (targets.size() == 1) {
            Entity entity = targets.iterator().next();
            if (!entity.hurtServer(level, damageSource, amount)) {
                throw ERROR_INVULNERABLE.create();
            }

            source.sendSuccess(() -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.dmg.other", amountText, Components.entity(source, entity)), true);

            return Command.SINGLE_SUCCESS;
        }

        List<Entity> affected = new ArrayList<>();
        for (Entity entity : targets) {
            if (entity.hurtServer(level, damageSource, amount)) {
                affected.add(entity);
            }
        }

        if (affected.isEmpty()) {
            throw EntityArgument.NO_ENTITIES_FOUND.create();
        }

        source.sendSuccess(() -> Feedback.successMessage(source, Constants.MOD_ID + ".commands.dmg.others", amountText, Components.affectedEntitiesNumber(affected)), true);

        return affected.size();
    }
}

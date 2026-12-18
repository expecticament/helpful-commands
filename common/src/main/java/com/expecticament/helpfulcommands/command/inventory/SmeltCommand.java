package com.expecticament.helpfulcommands.command.inventory;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.permission.HcPermissions;
import com.expecticament.helpfulcommands.text.CommandFeedback;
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
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.Optional;

public final class SmeltCommand extends BaseCommand {
    private static final PermissionCheck SMELT = HcPermissions.require(
            "command.smelt",
            PermissionLevel.GAMEMASTERS
    );
    private static final PermissionCheck SMELT_OTHERS = HcPermissions.require(
            "command.smelt.others",
            PermissionLevel.GAMEMASTERS
    );

    private static final DynamicCommandExceptionType ITEM_NOT_SMELTABLE = new DynamicCommandExceptionType(
            source -> CommandFeedback.errorMessage(
                    (CommandSourceStack) source,
                    Constants.MOD_ID + ".commands.smelt.error.item_not_smeltable"
            )
    );

    public SmeltCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand, SMELT);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        argumentBuilder
                .executes(SmeltCommand::executeSelf)
                .then(Commands.argument("targets", EntityArgument.players())
                        .requires(Commands.hasPermission(SMELT_OTHERS))
                        .executes(ctx -> executeOthers(
                                ctx,
                                EntityArgument.getPlayers(ctx, "targets"))
                        )
                );
    }

    private static int executeSelf(@NotNull CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer player = requirePlayer(source);
        ItemStack itemStack = player.getMainHandItem();
        if (itemStack.isEmpty()) {
            throw EMPTY_MAIN_HAND.create(source);
        }

        Component inputName = Components.item(itemStack);
        if (!smelt(itemStack, player)) {
            throw ITEM_NOT_SMELTABLE.create(source);
        }

        Component message = CommandFeedback.successMessage(
                source,
                Constants.MOD_ID + ".commands.smelt.self",
                inputName
        );
        source.sendSuccess(() -> message, true);

        return Command.SINGLE_SUCCESS;
    }

    private static int executeOthers(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Collection<ServerPlayer> targets
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ServerPlayer sourcePlayer = source.getPlayer();

        if (sourcePlayer != null && targets.size() == 1 && targets.contains(sourcePlayer)) {
            return executeSelf(ctx);
        }

        CommandFeedback<AffectedItem, Component> feedback = AffectedItem.feedback(
                source,
                Constants.MOD_ID + ".commands.smelt",
                StyleColor.AFFECTED_NEUTRAL
        );

        for (ServerPlayer target : targets) {
            ItemStack itemStack = target.getMainHandItem();
            if (itemStack.isEmpty()) {
                continue;
            }

            Component inputName = Components.item(itemStack);
            if (!smelt(itemStack, target)) {
                continue;
            }

            feedback.track(new AffectedItem(target, inputName), inputName);
        }

        if (feedback.isEmpty()) {
            return 0;
        }

        AffectedItem entry = feedback.getOnlyEntry();
        Component message = entry != null
                ? feedback.singleSuccessMessage(
                        Components.player(source, entry.player()),
                        entry.originalItem()
                )
                : feedback.multipleSuccessMessage(feedback.countComponent(CommandFeedback.PLAIN));

        source.sendSuccess(() -> message, true);

        return feedback.getTotal();
    }

    private static boolean smelt(@NotNull ItemStack itemStack, @NotNull ServerPlayer player) {
        ServerLevel level = player.level();
        SingleRecipeInput input = new SingleRecipeInput(itemStack.copy());
        RecipeManager recipes = level.recipeAccess();
        Optional<RecipeHolder<SmeltingRecipe>> recipe = recipes.getRecipeFor(RecipeType.SMELTING, input, level);

        ItemStack output = recipe
                .map(holder -> holder.value().assemble(input))
                .orElse(ItemStack.EMPTY);

        if (output.isEmpty()) {
            return false;
        }

        output.setCount(itemStack.getCount());
        player.setItemInHand(InteractionHand.MAIN_HAND, output);

        return true;
    }
}

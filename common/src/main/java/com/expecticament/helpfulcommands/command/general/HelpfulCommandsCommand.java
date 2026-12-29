package com.expecticament.helpfulcommands.command.general;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.command.HcCommand;
import com.expecticament.helpfulcommands.api.command.HcCommandCategory;
import com.expecticament.helpfulcommands.api.config.HcSetting;
import com.expecticament.helpfulcommands.api.config.SettingManager;
import com.expecticament.helpfulcommands.api.config.SettingType;
import com.expecticament.helpfulcommands.api.config.error.SettingError;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.api.module.ModuleManager;
import com.expecticament.helpfulcommands.api.module.error.ModuleError;
import com.expecticament.helpfulcommands.api.style.HcStyle;
import com.expecticament.helpfulcommands.api.style.StyleColor;
import com.expecticament.helpfulcommands.api.style.StyleManager;
import com.expecticament.helpfulcommands.api.style.StyleSymbol;
import com.expecticament.helpfulcommands.api.style.error.StyleSetError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.command.BaseCommand;
import com.expecticament.helpfulcommands.command.CommandExceptions;
import com.expecticament.helpfulcommands.command.CommandManagerImpl;
import com.expecticament.helpfulcommands.command.suggestion.ModuleSuggestionProvider;
import com.expecticament.helpfulcommands.command.suggestion.StyleSuggestionProvider;
import com.expecticament.helpfulcommands.permission.PermissionRequirement;
import com.expecticament.helpfulcommands.text.*;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import com.expecticament.helpfulcommands.util.CommandDispatcherUtil;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.*;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.*;

public final class HelpfulCommandsCommand extends BaseCommand {
    private static final PermissionRequirement HELPFULCOMMANDS_CONFIG =
            new PermissionRequirement("command.helpfulcommands.config", PermissionLevel.ADMINS);

    private static final PermissionRequirement HELPFULCOMMANDS_CONFIG_SETTING =
            new PermissionRequirement("command.helpfulcommands.config.setting", PermissionLevel.ADMINS);

    private static final PermissionRequirement HELPFULCOMMANDS_CONFIG_MODULE =
            new PermissionRequirement("command.helpfulcommands.config.module", PermissionLevel.ADMINS);

    private static final PermissionRequirement HELPFULCOMMANDS_CONFIG_STYLE =
            new PermissionRequirement("command.helpfulcommands.config.style", PermissionLevel.ADMINS);

    private static final DynamicCommandExceptionType CONFIG_NOT_INITIALIZED = CommandExceptions.simple(
            Constants.MOD_ID + ".commands.helpfulcommands.config.error.not_initialized"
    );

    private static final Dynamic2CommandExceptionType SETTING_NOT_FOUND = CommandExceptions.withComponent(
            Constants.MOD_ID + ".commands.helpfulcommands.config.setting.error.not_found"
    );

    private static final Dynamic2CommandExceptionType SETTING_INVALID_VALUE = CommandExceptions.withComponent(
            Constants.MOD_ID + ".commands.helpfulcommands.config.setting.error.invalid_value"
    );

    private static final Dynamic2CommandExceptionType MODULE_NOT_FOUND = CommandExceptions.withComponent(
            Constants.MOD_ID + ".commands.helpfulcommands.config.module.error.not_found"
    );

    private static final Dynamic2CommandExceptionType STYLE_NOT_FOUND = CommandExceptions.withComponent(
            Constants.MOD_ID + ".commands.helpfulcommands.config.style.error.not_found"
    );

    private static final int COMMANDS_PAGE_SIZE = 16;

    private static abstract class CommandListEntry {}

    private static final class CommandListEntryCategory extends CommandListEntry {
        private final HcCommandCategory category;

        public CommandListEntryCategory(@NotNull HcCommandCategory category) {
            this.category = category;
        }

        public @NotNull HcCommandCategory getCategory() {
            return category;
        }
    }

    private static final class CommandListEntryCommand extends CommandListEntry {
        private final HcCommand command;
        private final Set<String> aliases;
        private final boolean canUse;
        private final StyleSymbol treeSymbol;

        public CommandListEntryCommand(
                @NotNull HcCommand command,
                @Nullable Set<String> aliases,
                boolean canUse,
                @NotNull StyleSymbol treeSymbol
        ) {
            this.command = command;
            this.aliases = aliases != null ? Set.copyOf(aliases) : Set.of();
            this.canUse = canUse;
            this.treeSymbol = treeSymbol;
        }

        public @NotNull HcCommand getCommand() {
            return command;
        }

        public @NotNull Set<String> getAliases() {
            return aliases;
        }

        public boolean canUse() {
            return canUse;
        }

        public @NotNull StyleSymbol getTreeSymbol() {
            return treeSymbol;
        }
    }

    public HelpfulCommandsCommand(@NotNull HcCommand hcCommand) {
        super(hcCommand);
    }

    @Override
    protected void buildTree(
            @NotNull LiteralArgumentBuilder<CommandSourceStack> argumentBuilder,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandBuildContext buildContext,
            @NotNull Commands.CommandSelection commandSelection
    ) {
        LiteralArgumentBuilder<CommandSourceStack> configSettingGet = Commands.literal("get");
        LiteralArgumentBuilder<CommandSourceStack> configSettingSet = Commands.literal("set");
        LiteralArgumentBuilder<CommandSourceStack> configSettingReset = Commands.literal("reset");
        for (HcSetting<?> setting : HelpfulCommands.api().getSettingManager().getSettings()) {
            configSettingGet.then(Commands.literal(setting.getId()));
            configSettingSet.then(buildSettingSetBranch(setting));
            configSettingReset.then(Commands.literal(setting.getId())
                    .executes(ctx -> resetSettingValue(ctx, setting))
            );
        }

        argumentBuilder
                .executes(this::about)
                .then(Commands.literal("about").executes(this::about))
                .then(Commands.literal("commands")
                        .executes(ctx -> commands(
                                ctx,
                                dispatcher,
                                false,
                                1
                        ))
                        .then(Commands.argument("show_all", BooleanArgument.bool())
                                .executes(ctx -> commands(
                                        ctx,
                                        dispatcher,
                                        BooleanArgument.getBool(ctx, "show_all"),
                                        1
                                ))
                                .then(Commands.argument("page", IntegerArgument.integer(1))
                                        .executes(ctx -> commands(
                                                ctx,
                                                dispatcher,
                                                BooleanArgument.getBool(ctx, "show_all"),
                                                IntegerArgument.getInteger(ctx, "page")
                                        ))
                                )
                        )
                )
                .then(Commands.literal("config")
                        .requires(HELPFULCOMMANDS_CONFIG.asPredicate())
                        .then(Commands.literal("setting")
                                .requires(HELPFULCOMMANDS_CONFIG_SETTING.asPredicate())
                                .then(Commands.literal("list")
                                        .then(Commands.argument("page", IntegerArgument.integer(1))

                                        )
                                )
                                .then(configSettingGet)
                                .then(configSettingSet)
                                .then(configSettingReset)
                        )
                        .then(Commands.literal("module")
                                .requires(HELPFULCOMMANDS_CONFIG_MODULE.asPredicate())
                                .then(Commands.literal("list")
                                        .then(Commands.argument("page", IntegerArgument.integer(1))

                                        )
                                )
                                .then(Commands.literal("get")

                                )
                                .then(Commands.literal("set")
                                        .then(Commands.argument("module", StringArgument.word())
                                                .suggests(
                                                        SuggestionProviders.serverOnly(new ModuleSuggestionProvider())
                                                )
                                                .then(Commands.argument("enabled", BooleanArgument.bool())
                                                        .executes(ctx ->
                                                                setModuleEnabled(
                                                                        ctx,
                                                                        StringArgument.getString(ctx, "module"),
                                                                        BooleanArgument.getBool(ctx, "enabled")
                                                                )
                                                        )
                                                )
                                        )
                                )
                                .then(Commands.literal("reset")
                                        .then(Commands.argument("module", StringArgument.word())
                                                .suggests(
                                                        SuggestionProviders.serverOnly(new ModuleSuggestionProvider())
                                                )
                                                .executes(ctx -> setModuleEnabled(
                                                        ctx,
                                                        StringArgument.getString(ctx, "module"),
                                                        null
                                                ))
                                        )
                                )
                        )
                        .then(Commands.literal("style")
                                .requires(HELPFULCOMMANDS_CONFIG_STYLE.asPredicate())
                                .then(Commands.literal("list")
                                        .then(Commands.argument("page", IntegerArgument.integer(1))

                                        )
                                )
                                .then(Commands.literal("info")
                                        .then(Commands.argument("style", IdentifierArgument.id())
                                                .suggests(SuggestionProviders.serverOnly(new StyleSuggestionProvider()))
                                        )
                                )
                                .then(Commands.literal("get")

                                )
                                .then(Commands.literal("set")
                                        .then(Commands.argument("style", IdentifierArgument.id())
                                                .suggests(SuggestionProviders.serverOnly(new StyleSuggestionProvider()))
                                                .executes(ctx -> setActiveStyle(
                                                        ctx,
                                                        IdentifierArgument.getId(ctx, "style")
                                                ))
                                        )
                                )
                                .then(Commands.literal("reset")
                                        .executes(ctx -> setActiveStyle(
                                                ctx,
                                                HcStyle.DEFAULT.getId()
                                        ))
                                )
                        )
                )
                .then(Commands.literal("preferences")

                );
    }

    private <T> @NotNull LiteralArgumentBuilder<CommandSourceStack> buildSettingSetBranch(
            @NotNull HcSetting<T> setting
    ) {
        LiteralArgumentBuilder<CommandSourceStack> branch = Commands.literal(setting.getId());

        Class<T> valueClass = setting.getType().getValueClass();
        Command<CommandSourceStack> execute = ctx -> setSettingValue(
                ctx,
                setting,
                ctx.getArgument("value", valueClass)
        );

        switch (setting.getType()) {
            case SettingType.BooleanType _ -> branch.then(
                    Commands.argument("value", BooleanArgument.bool())
                            .executes(execute)
            );
            case SettingType.IntegerType type -> branch.then(
                    Commands.argument("value", IntegerArgument.integer(type.min(), type.max()))
                            .executes(execute)
            );
            case SettingType.DoubleType type -> branch.then(
                    Commands.argument("value", DoubleArgument.doubleArg(type.min(), type.max()))
                            .executes(execute)
            );
            case SettingType.StringType _ -> branch.then(
                    Commands.argument("value", StringArgument.string())
                            .executes(execute)
            );
            case SettingType.EnumType<?> type -> {
                for (Enum<?> constant : type.enumClass().getEnumConstants()) {
                    branch.then(Commands.literal(constant.name().toLowerCase(Locale.ROOT))
                            .executes(ctx ->
                                    setSettingValue(ctx, setting, valueClass.cast(constant))
                            )
                    );
                }
            }
        }

        return branch;
    }

    //region About
    private int about(@NotNull CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();

        Component versionEntry = new ComponentBuilder(source)
                .appendTranslatable(
                        getBaseTranslationKey() + ".about.details.version",
                        Components.colorStyle(StyleColor.LIST_ENTRY),
                        getModVersionComponent(source)
                )
                .build();
        String apiVersion = HelpfulCommands.api().getApiVersion();
        Component apiVersionEntry = new ComponentBuilder(source)
                .appendTranslatable(
                        getBaseTranslationKey() + ".about.details.api_version",
                        Components.colorStyle(StyleColor.LIST_ENTRY),
                        Component.literal(apiVersion).setStyle(Style.EMPTY.withColor(getVersionColor(apiVersion)))
                )
                .build();
        Component authorEntry = new ComponentBuilder(source)
                .appendTranslatable(
                        getBaseTranslationKey() + ".about.details.author",
                        Components.colorStyle(StyleColor.LIST_ENTRY),
                        Components.link(source, "expecticament", URI.create("https://expecticament.com"))
                )
                .build();
        Component minecraftVersionEntry = new ComponentBuilder(source)
                .appendTranslatable(
                        getBaseTranslationKey() + ".about.environment.minecraft_version",
                        Components.colorStyle(StyleColor.LIST_ENTRY),
                        Component
                                .literal(SharedConstants.getCurrentVersion().name())
                                .setStyle(Components.colorStyle(StyleColor.SECONDARY))
                )
                .build();
        Component platformEntry = new ComponentBuilder(source)
                .appendTranslatable(
                        getBaseTranslationKey() + ".about.environment.mod_loader",
                        Components.colorStyle(StyleColor.LIST_ENTRY),
                        Component
                                .literal(HelpfulCommands.api().getPlatform().getType().getDisplayName())
                                .setStyle(Components.colorStyle(StyleColor.SECONDARY))
                )
                .build();
        Component serverTypeEntry = new ComponentBuilder(source)
                .appendTranslatable(
                        getBaseTranslationKey() + ".about.environment.server_type",
                        Components.colorStyle(StyleColor.LIST_ENTRY),
                        Component
                                .literal(TranslationManager.translate(
                                        source,
                                        getBaseTranslationKey() + ".about.environment.server_type."
                                                + HelpfulCommands.api()
                                                        .getPlatform()
                                                        .getEnvironmentType()
                                                        .name()
                                                        .toLowerCase(Locale.ROOT))
                                )
                                .setStyle(Components.colorStyle(StyleColor.SECONDARY))
                )
                .build();
        Component documentationLink = Components.link(
                source,
                TranslationManager.translate(
                        source,
                        getBaseTranslationKey() + ".about.links.documentation"
                ),
                URI.create("https://helpfulcommands.expecticament.com")
        );
        Component gitHubLink = Components.link(
                source,
                "GitHub",
                URI.create("https://github.com/expecticament/helpful-commands")
        );
        Component modrinthLink = Components.link(
                source, "Modrinth",
                URI.create("https://modrinth.com/mod/helpful-commands")
        );
        Component curseForgeLink = Components.link(
                source, "CurseForge",
                URI.create("https://www.curseforge.com/minecraft/mc-mods/helpful-commands")
        );
        Component bullet = new ComponentBuilder(source)
                .appendWhitespace()
                .appendLiteral(styleManager.getSymbol(StyleSymbol.BULLET_POINT))
                .appendWhitespace()
                .build();

        ComponentBuilder message = new ComponentBuilder(source)
                .appendComponent(Components.title(
                        Constants.MOD_NAME,
                        TranslationManager.translate(source, getBaseTranslationKey() + ".about"))
                )
                .appendWhitespace()
                .appendTranslatable("modmenu.descriptionTranslation." + Constants.MOD_ID)
                .appendNewline()
                .appendComponent(Components.section(
                        TranslationManager.translate(
                                source,
                                getBaseTranslationKey() + ".about.details")
                        )
                )
                .appendComponent(Components.intoBulletedListEntry(versionEntry))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(apiVersionEntry))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(authorEntry))
                .appendNewline()
                .appendNewline()
                .appendComponent(Components.section(
                        TranslationManager.translate(
                                source,
                                getBaseTranslationKey() + ".about.environment")
                        )
                )
                .appendComponent(Components.intoBulletedListEntry(minecraftVersionEntry))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(platformEntry))
                .appendNewline()
                .appendComponent(Components.intoBulletedListEntry(serverTypeEntry))
                .appendNewline()
                .appendNewline()
                .appendComponent(Components.section(
                        TranslationManager.translate(
                                source,
                                getBaseTranslationKey() + ".about.links")
                        )
                )
                .appendComponent(bullet)
                .appendComponent(documentationLink)
                .appendComponent(bullet)
                .appendComponent(gitHubLink)
                .appendComponent(bullet)
                .appendComponent(modrinthLink)
                .appendComponent(bullet)
                .appendComponent(curseForgeLink)
                .appendComponent(bullet);

        source.sendSystemMessage(message.build());

        return Command.SINGLE_SUCCESS;
    }

    private @NotNull Component getModVersionComponent(@NotNull CommandSourceStack source) {
        String version = HelpfulCommands.api().getModVersion();
        MutableComponent component = Component.literal(version);

        if (version.contains("alpha")) {
            HoverEvent hoverEvent = new HoverEvent.ShowText(new ComponentBuilder(source)
                    .appendTranslatable(getBaseTranslationKey() + ".about.details.version_warning.alpha")
                    .build()
            );
            return component.setStyle(Style.EMPTY.withColor(getVersionColor(version)).withHoverEvent(hoverEvent));
        }
        if (version.contains("beta")) {
            HoverEvent hoverEvent = new HoverEvent.ShowText(new ComponentBuilder(source)
                    .appendTranslatable(getBaseTranslationKey() + ".about.details.version_warning.beta")
                    .build()
            );
            return component.setStyle(Style.EMPTY.withColor(getVersionColor(version)).withHoverEvent(hoverEvent));
        }

        return component.setStyle(Style.EMPTY.withColor(getVersionColor(version)));
    }

    private static @NotNull ChatFormatting getVersionColor(@NotNull String version) {
        if (version.contains("alpha")) {
            return ChatFormatting.RED;
        }
        if (version.contains("beta")) {
            return ChatFormatting.YELLOW;
        }
        if (version.equals("unknown")) {
            return ChatFormatting.GRAY;
        }

        return ChatFormatting.GREEN;
    }
    //endregion

    //region Commands
    private int commands(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            boolean showAll,
            int page
    ) {
        CommandSourceStack source = ctx.getSource();
        CommandManagerImpl commandManager = HelpfulCommands.api().getCommandManager();
        Map<HcCommandCategory, List<HcCommand>> byCategory = commandManager.getCommandsByCategory();
        Map<String, Set<String>> aliasesByCommand = CommandDispatcherUtil.getAliasesByCommand(dispatcher);

        MutableComponent message = Component.empty().append(Components.title(
                Constants.MOD_NAME,
                TranslationManager.translate(source, getBaseTranslationKey() + ".commands"))
        );

        List<CommandListEntry> entries = new ArrayList<>();
        for (Map.Entry<HcCommandCategory, List<HcCommand>> entry : byCategory.entrySet()) {
            HcCommandCategory category = entry.getKey();
            List<HcCommand> commands = entry.getValue();
            if (commands.isEmpty()) {
                continue;
            }

            List<CommandListEntryCommand> visibleCommands = new ArrayList<>();
            for (HcCommand command : commands) {
                CommandNode<CommandSourceStack> node = dispatcher.getRoot().getChild(command.getName());
                boolean canUse = node != null && node.canUse(source);
                if (!showAll && !canUse) {
                    continue;
                }

                visibleCommands.add(new CommandListEntryCommand(
                        command,
                        aliasesByCommand.get(command.getName()),
                        canUse,
                        StyleSymbol.LIST_TRAILING)
                );
            }

            if (visibleCommands.isEmpty()) {
                continue;
            }

            entries.add(new CommandListEntryCategory(category));
            CommandListEntryCommand last = visibleCommands.getLast();
            for (CommandListEntryCommand visible : visibleCommands) {
                boolean isLast = visible == last;
                entries.add(isLast
                        ? new CommandListEntryCommand(
                                visible.getCommand(),
                                visible.getAliases(),
                                visible.canUse(),
                                StyleSymbol.LIST_ENDING
                        )
                        : visible
                );
            }
        }

        if (entries.isEmpty()) {
            message.append(Component
                    .literal(TranslationManager.translate(
                            source,
                            getBaseTranslationKey() + ".commands.no_available_commands")
                    )
                    .setStyle(Components.colorStyle(StyleColor.SUBTLE)));
        } else {
            message.append(Pagination.of(
                    source,
                    entries,
                    page,
                    COMMANDS_PAGE_SIZE,
                    entry -> renderCommandListEntry(source, dispatcher, entry),
                    "/hc commands " + showAll + " %d")
            );
        }

        source.sendSystemMessage(message);

        return entries.size();
    }

    private @NotNull Component renderCommandListEntry(
            @NotNull CommandSourceStack source,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull CommandListEntry entry
    ) {
        if (entry instanceof CommandListEntryCategory category) {
            return getCategoryComponent(source, category.getCategory());
        }
        if (entry instanceof CommandListEntryCommand command) {
            return getCommandComponent(
                    source,
                    dispatcher,
                    command.getCommand(),
                    command.getAliases(),
                    command.canUse(),
                    command.getTreeSymbol()
            );
        }

        return Component.empty();
    }

    private static @NotNull Component getCategoryComponent(
            @NotNull CommandSourceStack source,
            @NotNull HcCommandCategory category
    ) {
        String id = category.getId();
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();
        Style categoryNameStyle = Components.colorStyle(StyleColor.TERTIARY);

        String categoryNameTrKey = category.getNameTranslationKey();
        String categoryName = TranslationManager.translate(source, categoryNameTrKey);
        if (categoryName.isBlank() || categoryName.equals(categoryNameTrKey)) {
            categoryName = id;
        }

        ComponentBuilder hover = new ComponentBuilder(source)
                .appendComponent(Component.literal(categoryName).setStyle(categoryNameStyle));

        String categoryDescriptionTrKey = category.getDescriptionTranslationKey();
        String categoryDescription = TranslationManager.translate(source, categoryDescriptionTrKey);
        boolean hasDescription = !categoryDescription.isBlank()
                && !categoryDescription.equals(categoryDescriptionTrKey);
        if (hasDescription) {
            hover.appendLiteral(categoryDescription, Components.colorStyle(StyleColor.BODY));
        }

        MutableComponent name = Component.literal(categoryName).setStyle(
                categoryNameStyle.withHoverEvent(hasDescription ? new HoverEvent.ShowText(hover.build()) : null)
        );

        return Component.literal(styleManager.getSymbol(StyleSymbol.LIST_STARTING))
                .setStyle(categoryNameStyle)
                .append(name);
    }

    private @NotNull Component getCommandComponent(
            @NotNull CommandSourceStack source,
            @NotNull CommandDispatcher<CommandSourceStack> dispatcher,
            @NotNull HcCommand command,
            @NotNull Set<String> aliases,
            boolean canUse,
            @NotNull StyleSymbol symbol
    ) {
        String commandName = command.getName();
        StyleManager styleManager = HelpfulCommands.api().getStyleManager();
        CommandNode<CommandSourceStack> node = dispatcher.getRoot().getChild(commandName);

        Style commandNameStyle = Components.colorStyle(canUse ? StyleColor.AVAILABLE : StyleColor.UNAVAILABLE);

        ComponentBuilder hover = new ComponentBuilder(source)
                .appendComponent(Component.literal("/" + commandName).setStyle(commandNameStyle));

        String commandDescriptionTrKey = command.getDescriptionTranslationKey();
        String commandDescription = TranslationManager.translate(source, commandDescriptionTrKey);
        if (!commandDescription.isBlank() && !commandDescription.equals(commandDescriptionTrKey)) {
            hover
                    .appendNewline()
                    .appendLiteral(commandDescription, Components.colorStyle(StyleColor.BODY));
        }

        if (canUse) {
            MutableComponent usageComponent = Component.empty().setStyle(Components.colorStyle(StyleColor.SUBTLE));

            Map<CommandNode<CommandSourceStack>, String> usage = dispatcher.getSmartUsage(node, source);
            if (!usage.isEmpty()) {
                for (String entry : usage.values()) {
                    usageComponent.append(Component.literal("\n/" + commandName + " " + entry));
                }

                hover
                        .appendNewline()
                        .appendComponent(usageComponent);
            }
        }

        HcModule module = command.getModule();
        if (module != null && !HelpfulCommands.api().getModuleManager().isModuleEnabled(module.getId())) {
            hover
                    .appendNewline()
                    .appendNewline()
                    .appendLiteral(
                            styleManager.getSymbol(StyleSymbol.CROSS),
                            Components.colorStyle(StyleColor.UNAVAILABLE)
                    )
                    .appendWhitespace()
                    .appendTranslatable(
                            getBaseTranslationKey() + ".commands.command_disabled",
                            Components.colorStyle(StyleColor.UNAVAILABLE)
                    );
        }

        ClickEvent clickEvent = canUse ? new ClickEvent.SuggestCommand("/" + commandName + " ") : null;

        MutableComponent commandNameComponent = Component.literal("/" + commandName).setStyle(commandNameStyle
                .withHoverEvent(new HoverEvent.ShowText(hover.build()))
                .withClickEvent(clickEvent)
        );

        MutableComponent commandAliasesComponent = Component.empty();
        if (!aliases.isEmpty()) {
            ComponentBuilder aliasesHover = new ComponentBuilder(source)
                    .appendTranslatable(
                            getBaseTranslationKey() + ".commands.aliases",
                            commandNameComponent
                    )
                    .appendNewline();
            for (String alias : aliases) {
                aliasesHover
                        .appendNewline()
                        .appendComponent(Components.intoBulletedListEntry(Component.literal("/" + alias)));
            }

            commandAliasesComponent = Component
                    .literal(" %s+%d%s".formatted(
                            styleManager.getSymbol(StyleSymbol.ALIAS_PREFIX),
                            aliases.size(),
                            styleManager.getSymbol(StyleSymbol.ALIAS_SUFFIX))
                    )
                    .setStyle(Components.colorStyle(StyleColor.ALIAS)
                            .withHoverEvent(new HoverEvent.ShowText(aliasesHover.build())));
        }

        MutableComponent moduleComponent = Component.empty();
        if (module != null) {
            Component moduleHover = new ComponentBuilder(source)
                    .appendTranslatable(
                            getBaseTranslationKey() + ".commands.module",
                            commandNameComponent,
                            Components.module(source, module)
                    )
                    .build();
            moduleComponent
                    .append(" ")
                    .append(Components.moduleIcon(module, new HoverEvent.ShowText(moduleHover)));
        }

        return Component.literal(styleManager.getSymbol(symbol))
                .setStyle(Components.colorStyle(StyleColor.TERTIARY))
                .append(" ")
                .append(commandNameComponent)
                .append(commandAliasesComponent)
                .append(moduleComponent);
    }
    //endregion

    //region Settings
    private <T> int setSettingValue(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull HcSetting<T> setting,
            @NotNull T value
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        SettingManager manager = HelpfulCommands.api().getSettingManager();

        Component settingName = Component.literal(setting.getId()).setStyle(Components.colorStyle(StyleColor.PRIMARY));

        Result<T, SettingError> result = manager.setValue(setting, value);
        if (!result.isSuccess()) {
            throw switch (result.getError()) {
                case NOT_INITIALIZED -> CONFIG_NOT_INITIALIZED.create(source);
                case NOT_FOUND -> SETTING_NOT_FOUND.create(source, settingName);
                case INVALID_VALUE -> SETTING_INVALID_VALUE.create(source, settingName);
            };
        }

        String displayedValue = result.getValue() instanceof Enum<?> constant
                ? constant.name().toLowerCase(Locale.ROOT)
                : result.getValue().toString();
        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey() + ".config.setting.set",
                settingName,
                Component.literal(displayedValue).setStyle(Components.colorStyle(StyleColor.PRIMARY))
        ), true);

        return Command.SINGLE_SUCCESS;
    }

    private <T> int resetSettingValue(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull HcSetting<T> setting
    ) throws CommandSyntaxException {
        return setSettingValue(ctx, setting, setting.getDefaultValue());
    }
    //endregion

    //region Modules
    private int setModuleEnabled(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull String moduleId,
            @Nullable Boolean enabled
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        ModuleManager manager = HelpfulCommands.api().getModuleManager();

        HcModule module = manager.getModule(moduleId);
        if (module == null) {
            throw MODULE_NOT_FOUND.create(source, Components.module(source, moduleId));
        }

        boolean newEnabled = enabled != null
                ? enabled
                : module.isEnabledByDefault(HelpfulCommands.api().getPlatform().getEnvironmentType());
        Result<HcModule, ModuleError> result = manager.setModuleEnabled(moduleId, newEnabled);
        if (result.hasError(ModuleError.NOT_INITIALIZED)) {
            throw CONFIG_NOT_INITIALIZED.create(source);
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey() + ".config.module.set." + newEnabled,
                Components.module(source, module)
        ), true);

        return Command.SINGLE_SUCCESS;
    }
    //endregion

    //region Styles
    private int setActiveStyle(
            @NotNull CommandContext<CommandSourceStack> ctx,
            @NotNull Identifier id
    ) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        StyleManager manager = HelpfulCommands.api().getStyleManager();

        Result<HcStyle, StyleSetError> result = manager.setActiveStyle(id);
        if (result.hasError(StyleSetError.NOT_INITIALIZED)) {
            throw CONFIG_NOT_INITIALIZED.create(source);
        }
        if (result.hasError(StyleSetError.NOT_FOUND)) {
            throw STYLE_NOT_FOUND.create(source, Components.style(source, id.toString()));
        }

        source.sendSuccess(() -> CommandFeedback.successMessage(
                source,
                getBaseTranslationKey() + ".config.style.set",
                Components.style(source, result.getValue())
        ), true);

        return Command.SINGLE_SUCCESS;
    }
    //endregion
}

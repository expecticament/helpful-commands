package com.expecticament.helpfulcommands.module;

import com.expecticament.helpfulcommands.HelpfulCommands;
import com.expecticament.helpfulcommands.api.module.HcModule;
import com.expecticament.helpfulcommands.api.module.ModuleManager;
import com.expecticament.helpfulcommands.api.module.error.ModuleError;
import com.expecticament.helpfulcommands.api.util.Result;
import com.expecticament.helpfulcommands.config.ConfigStore;
import com.expecticament.helpfulcommands.util.CommandDispatcherUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ModuleManagerImpl implements ModuleManager {
    private final Map<String, HcModule> modules = new LinkedHashMap<>();

    public ModuleManagerImpl() {
        registerModule(HcModule.FUN);
        registerModule(HcModule.DANGEROUS);
    }

    @Override
    public @NotNull List<HcModule> getModules() {
        return List.copyOf(modules.values());
    }

    @Override
    public @Nullable HcModule getModule(@NotNull String moduleId) {
        return modules.get(moduleId);
    }

    @Override
    public boolean isModuleEnabled(@NotNull String moduleId) {
        return ConfigStore.isInitialized()
                && modules.containsKey(moduleId)
                && ConfigStore.read().getModules().getOrDefault(moduleId, false);
    }

    @Override
    public @NotNull Result<HcModule, ModuleError> setModuleEnabled(@NotNull String moduleId, boolean enabled) {
        if (!ConfigStore.isInitialized()) {
            return Result.failure(ModuleError.NOT_INITIALIZED, "Configuration is not initialized");
        }

        HcModule registered = modules.get(moduleId);
        if (registered == null) {
            return Result.failure(ModuleError.NOT_FOUND, "Module not found: " + moduleId);
        }

        Boolean previous = ConfigStore.read().getModules().put(moduleId, enabled);
        if (previous == null || previous != enabled) {
            ConfigStore.markDirty();
            CommandDispatcherUtil.sendCommands(HelpfulCommands.getServer());
        }

        return Result.success(registered);
    }

    private void registerModule(@NotNull HcModule module) {
        String id = module.getId();
        if (modules.putIfAbsent(id, module) != null) {
            throw new IllegalStateException("Module '" + id + "' is already registered");
        }
    }
}

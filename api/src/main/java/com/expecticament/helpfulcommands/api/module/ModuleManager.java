package com.expecticament.helpfulcommands.api.module;

import com.expecticament.helpfulcommands.api.module.error.ModuleError;
import com.expecticament.helpfulcommands.api.util.Result;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public interface ModuleManager {
    @NotNull List<HcModule> getModules();

    @Nullable HcModule getModule(@NotNull String moduleId);

    boolean isModuleEnabled(@NotNull String moduleId);

    @NotNull Result<HcModule, ModuleError> setModuleEnabled(@NotNull String moduleId, boolean enabled);
}

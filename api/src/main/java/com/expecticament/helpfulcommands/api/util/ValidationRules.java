package com.expecticament.helpfulcommands.api.util;

import com.expecticament.helpfulcommands.api.HelpfulCommandsAPI;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.regex.Pattern;

public final class ValidationRules {
    public static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_]+");
    public static final Pattern NAME_PATTERN = Pattern.compile("[A-Za-z0-9._-]+");
    public static final Pattern COMMAND_NAME_PATTERN = ID_PATTERN;

    private ValidationRules() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull Identifier requireValidId(@NotNull Identifier id, boolean builtIn) {
        if (Objects.requireNonNull(id, "id must not be null").getNamespace().equals(HelpfulCommandsAPI.MOD_ID)
                && !builtIn) {
            throw new IllegalArgumentException(
                    "This namespace cannot be used"
            );
        }
        return id;
    }

    public static @NotNull String requireValidId(@NotNull String id) {
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "ID must not be blank and must contain only lowercase English letters, digits, or underscores"
            );
        }
        return id;
    }

    public static @NotNull String requireValidName(@NotNull String name) {
        if (!NAME_PATTERN.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Name must not be blank and must contain only " +
                            "English letters, digits, dots, underscores, or hyphens"
            );
        }
        return name;
    }

    public static @NotNull String requireValidCommandName(@NotNull String name) {
        if (!COMMAND_NAME_PATTERN.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Name must not be blank and must contain only lowercase English letters, digits, or underscores"
            );
        }
        return name;
    }
}

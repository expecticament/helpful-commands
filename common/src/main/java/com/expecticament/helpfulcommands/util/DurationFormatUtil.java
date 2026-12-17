package com.expecticament.helpfulcommands.util;

import com.expecticament.helpfulcommands.Constants;
import com.expecticament.helpfulcommands.translation.TranslationManager;
import net.minecraft.commands.CommandSourceStack;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

public final class DurationFormatUtil {
    private static final String DAYS_KEY = Constants.MOD_ID + ".common.duration.days";
    private static final String HOURS_KEY = Constants.MOD_ID + ".common.duration.hours";
    private static final String MINUTES_KEY = Constants.MOD_ID + ".common.duration.minutes";
    private static final String SECONDS_KEY = Constants.MOD_ID + ".common.duration.seconds";

    private DurationFormatUtil() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static @NotNull String format(@NotNull CommandSourceStack source, long millis) {
        if (millis <= 0) {
            return format(source, Duration.ZERO);
        }
        return format(source, Duration.ofSeconds((millis + 999) / 1000));
    }

    public static @NotNull String format(@NotNull CommandSourceStack source, @NotNull Duration duration) {
        if (duration.isNegative() || duration.isZero()) {
            return TranslationManager.translate(source, SECONDS_KEY).formatted(0);
        }

        StringBuilder builder = new StringBuilder();
        append(builder, source, DAYS_KEY, duration.toDays());
        append(builder, source, HOURS_KEY, duration.toHoursPart());
        append(builder, source, MINUTES_KEY, duration.toMinutesPart());
        append(builder, source, SECONDS_KEY, duration.toSecondsPart());

        return builder.isEmpty()
                ? TranslationManager.translate(source, SECONDS_KEY).formatted(1)
                : builder.toString();
    }

    private static void append(
            @NotNull StringBuilder builder,
            @NotNull CommandSourceStack source,
            @NotNull String key,
            long value
    ) {
        if (value <= 0) {
            return;
        }
        if (!builder.isEmpty()) {
            builder.append(' ');
        }
        builder.append(TranslationManager.translate(source, key).formatted(value));
    }
}

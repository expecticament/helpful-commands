package com.expecticament.helpfulcommands.api.config;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public sealed interface SettingType<T> {
    @NotNull Class<T> getValueClass();

    default void validate(@NotNull T value) {
        Objects.requireNonNull(value, "value must not be null");
    }

    record BooleanType() implements SettingType<Boolean> {
        @Override
        public @NotNull Class<Boolean> getValueClass() {
            return Boolean.class;
        }
    }

    record IntegerType(int min, int max) implements SettingType<Integer> {
        public IntegerType {
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
        }

        @Override
        public @NotNull Class<Integer> getValueClass() {
            return Integer.class;
        }

        @Override
        public void validate(@NotNull Integer value) {
            SettingType.super.validate(value);

            if (value < min || value > max) {
                throw new IllegalArgumentException("value must be between " + min + " and " + max);
            }
        }
    }

    record DoubleType(double min, double max) implements SettingType<Double> {
        public DoubleType {
            if (!Double.isFinite(min)) {
                throw new IllegalArgumentException("min must be finite");
            }
            if (!Double.isFinite(max)) {
                throw new IllegalArgumentException("max must be finite");
            }
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
        }

        @Override
        public @NotNull Class<Double> getValueClass() {
            return Double.class;
        }

        @Override
        public void validate(@NotNull Double value) {
            SettingType.super.validate(value);

            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("value must be finite");
            }
            if (value < min || value > max) {
                throw new IllegalArgumentException("value must be between " + min + " and " + max);
            }
        }
    }

    record StringType() implements SettingType<String> {
        @Override
        public @NotNull Class<String> getValueClass() {
            return String.class;
        }
    }

    record EnumType<E extends Enum<E>>(@NotNull Class<E> enumClass) implements SettingType<E> {
        public EnumType {
            Objects.requireNonNull(enumClass, "enumClass must not be null");
        }

        @Override
        public @NotNull Class<E> getValueClass() {
            return enumClass;
        }
    }
}

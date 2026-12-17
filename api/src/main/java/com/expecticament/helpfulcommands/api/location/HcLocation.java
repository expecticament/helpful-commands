package com.expecticament.helpfulcommands.api.location;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public record HcLocation(
        @NotNull ResourceKey<Level> dimension,
        @NotNull Vec3 position,
        float yaw,
        float pitch
) {
    public static final Codec<HcLocation> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Level.RESOURCE_KEY_CODEC.fieldOf("dimension")
                            .forGetter(HcLocation::dimension),
                    Vec3.CODEC.fieldOf("position")
                            .forGetter(HcLocation::position),
                    Codec.FLOAT.optionalFieldOf("yaw", 0.0f)
                            .forGetter(HcLocation::yaw),
                    Codec.FLOAT.optionalFieldOf("pitch", 0.0f)
                            .forGetter(HcLocation::pitch)
            ).apply(instance, HcLocation::new));

    public HcLocation {
        Objects.requireNonNull(dimension, "dimension must not be null");
        Objects.requireNonNull(position, "position must not be null");

        if (!position.isFinite()) {
            throw new IllegalArgumentException("Position must be finite");
        }

        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)) {
            throw new IllegalArgumentException("Rotation must be finite");
        }
    }
}

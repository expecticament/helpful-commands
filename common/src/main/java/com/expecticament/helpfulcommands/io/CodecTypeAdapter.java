package com.expecticament.helpfulcommands.io;

import com.google.gson.*;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;

public record CodecTypeAdapter<T>(@NotNull Codec<T> codec) implements JsonSerializer<T>, JsonDeserializer<T> {
    @Override
    public JsonElement serialize(T value, Type type, JsonSerializationContext context) {
        return codec.encodeStart(JsonOps.INSTANCE, value).getOrThrow(JsonParseException::new);
    }

    @Override
    public T deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
        return codec.parse(JsonOps.INSTANCE, json).getOrThrow(JsonParseException::new);
    }
}

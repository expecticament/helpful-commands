package com.expecticament.helpfulcommands.util;

import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class SoundUtil {
    private SoundUtil() {
        throw new AssertionError("This class cannot be instantiated");
    }

    public static void playSound(@NotNull ServerPlayer player, @NotNull SoundEvent sound, float volume, float pitch) {
        // TODO: check player's preferences
        Holder<SoundEvent> holder = Holder.direct(SoundEvent.createVariableRangeEvent((sound).location()));
        Vec3 vec3 = player.position();
        player.connection.send(new ClientboundSoundPacket(
                holder,
                SoundSource.PLAYERS,
                vec3.x(),
                vec3.y(),
                vec3.z(),
                volume,
                pitch,
                player.getRandom().nextLong())
        );
    }
}

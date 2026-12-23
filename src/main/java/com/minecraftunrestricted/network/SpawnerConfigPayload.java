package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record SpawnerConfigPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SpawnerConfigPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("spawner_config"));
    public static final StreamCodec<ByteBuf, SpawnerConfigPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(SpawnerConfigPayload::new, SpawnerConfigPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

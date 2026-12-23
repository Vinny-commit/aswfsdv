package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record SpawnNowPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SpawnNowPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("spawn_now"));
    public static final StreamCodec<ByteBuf, SpawnNowPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(SpawnNowPayload::new, SpawnNowPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record OpenSpawnerPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<OpenSpawnerPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("open_spawner"));
    public static final StreamCodec<ByteBuf, OpenSpawnerPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(OpenSpawnerPayload::new, OpenSpawnerPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

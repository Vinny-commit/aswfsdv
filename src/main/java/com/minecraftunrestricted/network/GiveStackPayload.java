package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record GiveStackPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GiveStackPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("give_stack"));
    public static final StreamCodec<ByteBuf, GiveStackPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(GiveStackPayload::new, GiveStackPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

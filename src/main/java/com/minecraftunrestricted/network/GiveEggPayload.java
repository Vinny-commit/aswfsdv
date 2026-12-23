package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record GiveEggPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GiveEggPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("give_egg"));
    public static final StreamCodec<ByteBuf, GiveEggPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(GiveEggPayload::new, GiveEggPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

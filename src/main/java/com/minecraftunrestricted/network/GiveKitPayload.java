package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record GiveKitPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GiveKitPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("give_kit"));
    public static final StreamCodec<ByteBuf, GiveKitPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(GiveKitPayload::new, GiveKitPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

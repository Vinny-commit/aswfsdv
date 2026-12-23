package com.minecraftunrestricted.network;

import com.minecraftunrestricted.MinecraftUnrestricted;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Packet carrying one JSON document. */
public record ToolPayload(String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ToolPayload> TYPE =
            new CustomPacketPayload.Type<>(MinecraftUnrestricted.id("tool"));
    public static final StreamCodec<ByteBuf, ToolPayload> CODEC =
            ByteBufCodecs.STRING_UTF8.map(ToolPayload::new, ToolPayload::json);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

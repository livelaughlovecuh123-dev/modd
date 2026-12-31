package com.example.pocketdim;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells clients which players have wings. */
public record WingsPayload(UUID player, boolean on) implements CustomPacketPayload {
    public static final Type<WingsPayload> TYPE = new Type<>(PocketMod.id("wings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WingsPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, WingsPayload::player, ByteBufCodecs.BOOL, WingsPayload::on, WingsPayload::new);

    @Override
    public Type<WingsPayload> type() {
        return TYPE;
    }
}

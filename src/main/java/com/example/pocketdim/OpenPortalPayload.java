package com.example.pocketdim;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Key press: 0 pocket, 1 heaven, 2 hell, 3 toggle wings. */
public record OpenPortalPayload(int action) implements CustomPacketPayload {
    public static final Type<OpenPortalPayload> TYPE = new Type<>(PocketMod.id("open_portal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPortalPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenPortalPayload::action, OpenPortalPayload::new);

    @Override
    public Type<OpenPortalPayload> type() {
        return TYPE;
    }
}

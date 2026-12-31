package com.example.pocketdim;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sent from the client to the server when the portal key is pressed. */
public record OpenPortalPayload() implements CustomPacketPayload {
    public static final Type<OpenPortalPayload> TYPE = new Type<>(PocketMod.id("open_portal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPortalPayload> CODEC =
            StreamCodec.unit(new OpenPortalPayload());

    @Override
    public Type<OpenPortalPayload> type() {
        return TYPE;
    }
}

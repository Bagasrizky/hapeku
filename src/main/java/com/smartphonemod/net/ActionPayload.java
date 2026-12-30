package com.smartphonemod.net;

import com.smartphonemod.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Klien -> server: aksi pemain (JSON kecil, batas paket C2S 32 KB). */
public record ActionPayload(String kind, String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ActionPayload> TYPE = new CustomPacketPayload.Type<>(ModItems.id("action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ActionPayload::kind,
            ByteBufCodecs.STRING_UTF8, ActionPayload::json,
            ActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

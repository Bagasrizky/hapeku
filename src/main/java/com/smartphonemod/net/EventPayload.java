package com.smartphonemod.net;

import com.smartphonemod.ModItems;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server -> klien: event kecil (pesan baru, notifikasi, panggilan, dsb). */
public record EventPayload(String kind, String json) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<EventPayload> TYPE = new CustomPacketPayload.Type<>(ModItems.id("event"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EventPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EventPayload::kind,
            ByteBufCodecs.stringUtf8(900000), EventPayload::json,
            EventPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

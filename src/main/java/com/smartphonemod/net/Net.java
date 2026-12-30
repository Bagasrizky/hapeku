package com.smartphonemod.net;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class Net {
    private Net() {}

    /** Harus dipanggil di initializer umum (server & klien). */
    public static void registerPayloads() {
        PayloadTypeRegistry.clientboundPlay().register(SyncPayload.TYPE, SyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(EventPayload.TYPE, EventPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ActionPayload.TYPE, ActionPayload.CODEC);
    }

    public static void sync(ServerPlayer p, String json) {
        ServerPlayNetworking.send(p, new SyncPayload(json));
    }

    public static void event(ServerPlayer p, String type, String json) {
        ServerPlayNetworking.send(p, new EventPayload(type, json));
    }
}

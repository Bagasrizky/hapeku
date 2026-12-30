package com.smartphonemod.client;

import com.smartphonemod.item.SmartphoneItem;
import com.smartphonemod.net.EventPayload;
import com.smartphonemod.net.SyncPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class SmartphoneClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, ctx) -> ClientState.applySync(payload.json()));
        ClientPlayNetworking.registerGlobalReceiver(EventPayload.TYPE, (payload, ctx) -> ClientState.applyEvent(payload.kind(), payload.json()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());
        ClientTickEvents.END_CLIENT_TICK.register(ClientTicker::tick);
        SmartphoneItem.clientOpenHook = () -> PhoneScreen.open("home");
        HandController.init();
        NotificationHud.register();
        HeldScreenHud.register();
    }
}

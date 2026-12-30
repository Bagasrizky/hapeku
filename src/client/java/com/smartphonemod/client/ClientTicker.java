package com.smartphonemod.client;

import com.google.gson.JsonObject;
import com.smartphonemod.client.app.CameraApp;
import com.smartphonemod.client.compat.SoundCompat;
import net.minecraft.client.Minecraft;

/** Tick klien: baterai perangkat, dering telepon, musik. */
public final class ClientTicker {
    private static int tick;

    private ClientTicker() {}

    public static void tick(Minecraft mc) {
        if (mc.player == null) return;
        tick++;
        DeviceBattery.start();
        int pct = DeviceBattery.get().pct();
        ClientState.profile.battery = pct;
        if (tick % 100 == 0) {
            JsonObject o = new JsonObject();
            o.addProperty("pct", pct);
            ClientState.send("battery", o);
        }
        MusicPlayer.tick();

        ClientState.CallInfo c = ClientState.call;
        if (c != null && !"active".equals(c.state) && ++ClientState.ringTimer % 30 == 1) {
            SoundCompat.ring();
        }
        CameraApp.globalTick(mc);
    }
}

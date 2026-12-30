package com.smartphonemod.server;

import com.google.gson.JsonObject;
import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.Regions;
import net.minecraft.server.MinecraftServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Kurs mata uang: nilai bawaan (perkiraan) + penyegaran dari open.er-api.com bila server punya internet. */
public final class ExchangeRates {
    private static final Map<String, Double> RATES = new ConcurrentHashMap<>();
    public static volatile boolean live;
    public static volatile long updated;

    static {
        for (Regions.Currency c : Regions.CURRENCIES.values()) RATES.put(c.code(), c.perUsd());
    }

    private ExchangeRates() {}

    public static Map<String, Double> rates() {
        return RATES;
    }

    public static String json() {
        JsonObject o = new JsonObject();
        o.addProperty("live", live);
        o.addProperty("updated", updated);
        o.add("rates", Json.GSON.toJsonTree(RATES));
        return o.toString();
    }

    /** Aman dipanggil berulang; gagal = tetap memakai kurs terakhir. */
    public static void refreshAsync(MinecraftServer server) {
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://open.er-api.com/v6/latest/USD"))
                    .timeout(Duration.ofSeconds(8)).header("User-Agent", "MySmapho").GET().build();
            client.sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
                if (r.statusCode() != 200) return;
                JsonObject rt = Json.obj(r.body()).has("rates") ? Json.obj(r.body()).getAsJsonObject("rates") : null;
                if (rt == null) return;
                int n = 0;
                for (String code : Regions.CURRENCIES.keySet()) {
                    if (rt.has(code) && rt.get(code).isJsonPrimitive()) {
                        double v = rt.get(code).getAsDouble();
                        if (v > 0) {
                            RATES.put(code, v);
                            n++;
                        }
                    }
                }
                if (n > 0) {
                    live = true;
                    updated = System.currentTimeMillis();
                    SmartphoneMod.LOGGER.info("Kurs mata uang diperbarui ({} mata uang)", n);
                    server.execute(() -> ServerLogic.broadcastRates());
                }
            }).exceptionally(e -> {
                SmartphoneMod.LOGGER.warn("Gagal memperbarui kurs (memakai perkiraan offline): {}", e.toString());
                return null;
            });
        } catch (Exception e) {
            SmartphoneMod.LOGGER.warn("Gagal memperbarui kurs", e);
        }
    }
}

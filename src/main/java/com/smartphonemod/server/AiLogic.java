package com.smartphonemod.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.Regions;
import com.smartphonemod.net.Net;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ChatGJLS. Jika admin mengisi apiKey di config/mysmapho-ai.json, pertanyaan dikirim dari SERVER ke API
 * (format Anthropic Messages) sehingga kunci tidak pernah sampai ke klien. Tanpa kunci / saat gagal,
 * dijawab oleh asisten offline (waktu, baterai, saldo, resep, hitung sederhana, bantuan).
 */
public final class AiLogic {
    public static class Config {
        public boolean enabled = false;
        public String apiKey = "";
        public String model = "claude-haiku-5-5";
        public String endpoint = "https://api.anthropic.com/v1/messages";
        public int maxTokens = 300;
        public String systemPrompt = "You are ChatGJLS, a friendly assistant inside a smartphone in Minecraft. Answer briefly (at most 3 short sentences) in plain text.";
    }

    private static Config cfg = new Config();
    private static final Map<UUID, Long> LAST = new ConcurrentHashMap<>();
    private static final Pattern MATH = Pattern.compile("(-?\\d+(?:[.,]\\d+)?)\\s*([+\\-*/x:])\\s*(-?\\d+(?:[.,]\\d+)?)");

    private AiLogic() {}

    public static void load() {
        try {
            Path f = FabricLoader.getInstance().getConfigDir().resolve("mysmapho-ai.json");
            if (Files.exists(f)) {
                Config c = Json.parse(Files.readString(f), Config.class);
                if (c != null) cfg = c;
            } else {
                Files.writeString(f, Json.PRETTY.toJson(cfg));
            }
        } catch (IOException e) {
            SmartphoneMod.LOGGER.warn("Gagal memuat config AI", e);
        }
    }

    private static void reply(MinecraftServer server, ServerPlayer p, String text) {
        server.execute(() -> {
            JsonObject o = new JsonObject();
            o.addProperty("text", text);
            Net.event(p, "ai", o.toString());
        });
    }

    public static void ask(MinecraftServer server, ServerPlayer p, PhoneProfile me, String question) {
        question = question.replaceAll("\\p{Cntrl}", " ").trim();
        if (question.isEmpty() || question.length() > 300) return;
        long now = System.currentTimeMillis();
        if (now - LAST.getOrDefault(p.getUUID(), 0L) < 2500) {
            ServerLogic.toast(p, "Slow down a little");
            return;
        }
        LAST.put(p.getUUID(), now);
        final String q = question;
        if (!cfg.enabled || cfg.apiKey == null || cfg.apiKey.isBlank()) {
            reply(server, p, offline(q, p, me));
            return;
        }
        try {
            JsonObject body = new JsonObject();
            body.addProperty("model", cfg.model);
            body.addProperty("max_tokens", cfg.maxTokens);
            body.addProperty("system", cfg.systemPrompt + " The phone language code is '" + me.settings.language + "'; reply in that language.");
            JsonArray msgs = new JsonArray();
            JsonObject m = new JsonObject();
            m.addProperty("role", "user");
            m.addProperty("content", q);
            msgs.add(m);
            body.add("messages", msgs);
            HttpRequest req = HttpRequest.newBuilder(URI.create(cfg.endpoint)).timeout(Duration.ofSeconds(25))
                    .header("content-type", "application/json").header("x-api-key", cfg.apiKey).header("anthropic-version", "2023-06-01")
                    .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
            HttpClient.newHttpClient().sendAsync(req, HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
                String out = null;
                if (r.statusCode() == 200) {
                    JsonObject o = Json.obj(r.body());
                    if (o.has("content") && o.getAsJsonArray("content").size() > 0) {
                        out = Json.str(o.getAsJsonArray("content").get(0).getAsJsonObject(), "text", null);
                    }
                } else {
                    SmartphoneMod.LOGGER.warn("ChatGJLS API status {}", r.statusCode());
                }
                reply(server, p, out != null && !out.isBlank() ? out.trim() : offline(q, p, me));
            }).exceptionally(e -> {
                SmartphoneMod.LOGGER.warn("ChatGJLS API gagal: {}", e.toString());
                reply(server, p, offline(q, p, me));
                return null;
            });
        } catch (Exception e) {
            reply(server, p, offline(q, p, me));
        }
    }

    /** Asisten offline berbasis aturan. */
    static String offline(String q, ServerPlayer p, PhoneProfile me) {
        String s = q.toLowerCase(Locale.ROOT);
        Matcher m = MATH.matcher(s.replace("\u00d7", "*").replace("\u00f7", "/"));
        if (m.find()) {
            try {
                BigDecimal a = new BigDecimal(m.group(1).replace(',', '.')), b = new BigDecimal(m.group(3).replace(',', '.'));
                String op = m.group(2);
                BigDecimal r = switch (op) {
                    case "+" -> a.add(b);
                    case "-" -> a.subtract(b);
                    case "/", ":" -> b.signum() == 0 ? null : a.divide(b, MathContext.DECIMAL64);
                    default -> a.multiply(b);
                };
                return r == null ? "I can't divide by zero." : m.group(0).trim() + " = " + r.stripTrailingZeros().toPlainString();
            } catch (Exception ignored) {
            }
        }
        if (s.matches(".*\\b(time|jam|waktu|hora)\\b.*")) return "It's " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + " (server time).";
        if (s.matches(".*\\b(battery|baterai|bateri|bateria)\\b.*")) return "Your battery is at " + Math.round(me.battery) + "%.";
        if (s.matches(".*\\b(balance|saldo|money|uang|dinero|baki)\\b.*"))
            return me.bank.opened ? "Your balance is " + Regions.format(me.bank.balance, me.bank.currency) + "." : "Finish the device setup to open your bank account.";
        if (s.matches(".*\\b(recipe|craft|resep|receta)\\b.*")) return "Phone: IGI / RDR / ICI = iron, glass pane, redstone, diamond, copper. Power Cell: redstone + copper ingot + iron nugget.";
        if (s.matches(".*\\b(name|who are you|siapa|nama)\\b.*")) return "I'm ChatGJLS, the assistant of your MySmapho phone, " + p.getName().getString() + ".";
        if (s.matches(".*\\b(hi|hello|hey|halo|hai|hola)\\b.*")) return "Hi " + p.getName().getString() + "! Ask me about the time, your battery, your balance, recipes or simple math.";
        if (s.matches(".*\\b(help|bantuan|ayuda|bisa apa)\\b.*")) return "I can answer about time, battery, balance, recipes and math like 12*7. Server admins can enable full AI in config/mysmapho-ai.json.";
        return "I'm in offline mode, so I only know simple things (time, battery, balance, recipes, math). An admin can add an API key in config/mysmapho-ai.json to unlock full answers.";
    }
}

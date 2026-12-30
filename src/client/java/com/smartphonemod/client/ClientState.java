package com.smartphonemod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.smartphonemod.client.app.ChatApp;
import com.smartphonemod.client.app.MessagesApp;
import com.smartphonemod.client.compat.SoundCompat;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneLook;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.PhoneSettings;
import com.smartphonemod.net.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Salinan data pemain di klien + penanganan event dari server. */
public final class ClientState {
    public record PlayerEntry(String uuid, String name, int number, boolean online, String cur, boolean bank) {}

    public static final class CallInfo {
        public String state = "";
        public String uuid = "";
        public String name = "";
        public long activeSince;
        public boolean voice;
    }

    public static PhoneProfile profile = fresh();
    public static boolean synced;
    public static List<PlayerEntry> players = new ArrayList<>();
    public record SocialPost(long id, String uuid, String name, String text, long time, int likes, boolean liked) {}

    public static List<SocialPost> feed = new ArrayList<>(), allPosts = new ArrayList<>();
    public static CallInfo call;
    public static int ringTimer;
    /** Panggilan video (avatar) aktif; dipakai layar panggilan dan layar di tangan. */
    public static boolean videoMode;
    public static java.util.Map<String, Double> rates = defaultRates();
    public static boolean ratesLive;
    public static long ratesUpdated;

    private ClientState() {}

    private static PhoneProfile fresh() {
        PhoneProfile p = new PhoneProfile();
        p.normalize();
        return p;
    }

    private static java.util.Map<String, Double> defaultRates() {
        java.util.Map<String, Double> m = new java.util.HashMap<>();
        for (var c : com.smartphonemod.data.Regions.CURRENCIES.values()) m.put(c.code(), c.perUsd());
        return m;
    }

    public static void reset() {
        NotificationHud.clear();
        rates = defaultRates();
        ratesLive = false;
        profile = fresh();
        synced = false;
        players = new ArrayList<>();
        call = null;
        MusicPlayer.stop();
    }

    public static void send(String type, JsonObject data) {
        if (Minecraft.getInstance().getConnection() == null) return;
        ClientPlayNetworking.send(new ActionPayload(type, data == null ? "{}" : data.toString()));
    }

    public static void send(String type) {
        send(type, null);
    }

    /** Banner singkat (tidak masuk riwayat notifikasi). */
    public static void toast(String title, String text) {
        NotificationHud.flash("system", title, text);
    }

    public static void applySync(String json) {
        PhoneProfile p = Json.parse(json, PhoneProfile.class);
        if (p == null) return;
        p.normalize();
        profile = p;
        synced = true;
        Lang.set(p.settings.language);
        PhoneScreen.dataChanged();
    }

    public static void applyEvent(String type, String json) {
        try {
            switch (type) {
                case "look" -> {
                    PhoneLook l = Json.parse(json, PhoneLook.class);
                    if (l != null) {
                        l.sanitize();
                        profile.look = l;
                    }
                }
                case "settings" -> {
                    PhoneSettings s = Json.parse(json, PhoneSettings.class);
                    if (s != null) {
                        s.sanitize();
                        profile.settings = s;
                        Lang.set(s.language);
                    }
                }
                case "bank" -> {
                    PhoneProfile.Bank b = Json.parse(json, PhoneProfile.Bank.class);
                    if (b != null) profile.bank = b;
                }
                case "rates" -> {
                    JsonObject o = Json.obj(json);
                    ratesLive = Json.bool(o, "live", false);
                    ratesUpdated = Json.num(o, "updated", 0);
                    if (o.has("rates")) {
                        for (var e : o.getAsJsonObject("rates").entrySet()) rates.put(e.getKey(), e.getValue().getAsDouble());
                    }
                }
                case "toast" -> {
                    JsonObject o = Json.obj(json);
                    String arg = Json.str(o, "arg", "");
                    toast(Lang.t("Phone"), Lang.t(Json.str(o, "text", "")) + (arg.isEmpty() ? "" : " " + arg));
                }
                case "contacts" -> {
                    PhoneProfile.Contact[] c = Json.parse(json, PhoneProfile.Contact[].class);
                    profile.contacts = new ArrayList<>(List.of(c == null ? new PhoneProfile.Contact[0] : c));
                }
                case "calls" -> {
                    PhoneProfile.CallRecord[] c = Json.parse(json, PhoneProfile.CallRecord[].class);
                    profile.calls = new ArrayList<>(List.of(c == null ? new PhoneProfile.CallRecord[0] : c));
                }
                case "players" -> {
                    List<PlayerEntry> out = new ArrayList<>();
                    for (JsonElement e : com.google.gson.JsonParser.parseString(json).getAsJsonArray()) {
                        JsonObject o = e.getAsJsonObject();
                        out.add(new PlayerEntry(Json.str(o, "uuid", ""), Json.str(o, "name", "?"), (int) Json.num(o, "number", 0), Json.bool(o, "online", false),
                                Json.str(o, "cur", ""), Json.bool(o, "bank", false)));
                    }
                    players = out;
                }
                case "msg" -> onMessage(Json.obj(json));
                case "social" -> onSocial(Json.obj(json));
                case "ai" -> ChatApp.onReply(Json.str(Json.obj(json), "text", ""));
                case "notify" -> {
                    JsonObject o = Json.obj(json);
                    NotificationHud.post(Json.str(o, "app", "messages"), Json.str(o, "title", Lang.t("Message")), Json.str(o, "text", ""));
                    String tone = Json.str(o, "tone", "");
                    if (!tone.isEmpty()) SoundCompat.tone(tone, 1.0f);
                }
                case "call" -> onCall(Json.obj(json));
                default -> { }
            }
        } catch (Exception e) {
            com.smartphonemod.SmartphoneMod.LOGGER.warn("Event {} rusak", type, e);
        }
        PhoneScreen.dataChanged();
    }

    private static List<SocialPost> posts(com.google.gson.JsonArray arr) {
        List<SocialPost> out = new ArrayList<>();
        for (JsonElement e : arr) {
            JsonObject o = e.getAsJsonObject();
            out.add(new SocialPost(Json.num(o, "id", 0), Json.str(o, "uuid", ""), Json.str(o, "name", "?"), Json.str(o, "text", ""),
                    Json.num(o, "time", 0), (int) Json.num(o, "likes", 0), Json.bool(o, "liked", false)));
        }
        return out;
    }

    private static void onSocial(JsonObject o) {
        feed = posts(o.getAsJsonArray("feed"));
        allPosts = posts(o.getAsJsonArray("all"));
        List<String> f = new ArrayList<>();
        for (JsonElement e : o.getAsJsonArray("following")) f.add(e.getAsString());
        profile.following = f;
    }

    private static void onMessage(JsonObject o) {
        String peer = Json.str(o, "peer", "");
        PhoneProfile.Message m = Json.GSON.fromJson(o.get("msg"), PhoneProfile.Message.class);
        if (peer.isEmpty() || m == null) return;
        profile.peerNames.put(peer, Json.str(o, "name", "?"));
        List<PhoneProfile.Message> l = profile.chats.remove(peer);
        if (l == null) l = new ArrayList<>();
        l.add(m);
        while (l.size() > PhoneProfile.MAX_MESSAGES_PER_CHAT) l.remove(0);
        profile.chats.put(peer, l);
        if (!m.from.equals(profile.uuid) && MessagesApp.openChat != null && MessagesApp.openChat.equals(peer)) {
            m.read = true;
            JsonObject r = new JsonObject();
            r.addProperty("with", peer);
            send("mark_read", r);
        }
    }

    private static void onCall(JsonObject o) {
        String state = Json.str(o, "state", "");
        String uuid = Json.str(o, "uuid", "");
        String name = Json.str(o, "name", "?");
        boolean voice = Json.bool(o, "voice", false);
        if (state.equals("incoming") || state.equals("outgoing") || state.equals("active")) videoMode = Json.bool(o, "video", videoMode);
        else videoMode = false;
        switch (state) {
            case "incoming", "outgoing" -> {
                call = new CallInfo();
                call.state = state;
                call.uuid = uuid;
                call.name = name;
                call.voice = voice;
                ringTimer = 0;
                if (state.equals("incoming") && !profile.settings.silent) NotificationHud.post("phone", Lang.t("Incoming call"), name);
                PhoneScreen.showCall();
            }
            case "active" -> {
                if (call == null) call = new CallInfo();
                call.state = "active";
                call.uuid = uuid;
                call.name = name;
                call.voice = voice;
                call.activeSince = System.currentTimeMillis();
            }
            default -> {
                call = null;
                String msg = switch (state) {
                    case "unreachable" -> name + Lang.t(" is unreachable");
                    case "busy" -> name + Lang.t(" is busy");
                    case "timeout" -> Lang.t("No answer: ") + name;
                    case "declined" -> Lang.t("Call declined");
                    case "cancelled" -> Lang.t("Call cancelled");
                    default -> Lang.t("Call ended (") + Json.num(o, "seconds", 0) + Lang.t(" s)");
                };
                toast(Lang.t("Phone"), msg);
            }
        }
    }
}

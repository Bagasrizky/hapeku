package com.smartphonemod.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Apps;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneLook;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.PhoneSettings;
import com.smartphonemod.net.ActionPayload;
import com.smartphonemod.net.Net;
import com.smartphonemod.voice.CallVoiceBridge;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import com.smartphonemod.data.Regions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Semua logika server: sinkronisasi, pesan, kontak, panggilan, baterai, catatan. */
public final class ServerLogic {
    private static final int RING_TICKS = 600;

    private static final class Call {
        final UUID caller;
        final UUID callee;
        boolean active;
        boolean video;
        int ring;
        long startMs;

        Call(UUID caller, UUID callee) {
            this.caller = caller;
            this.callee = callee;
        }
    }

    private static MinecraftServer server;
    private static final Map<UUID, Call> CALLS = new HashMap<>();
    private static long ticks;
    private static long idCounter;

    private ServerLogic() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            PhoneStore.start(s);
            AiLogic.load();
            ExchangeRates.refreshAsync(s);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            FlashlightLogic.clearAll();
            PhoneStore.stop();
            CALLS.clear();
            CallVoiceBridge.clearAll();
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> onJoin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> onLeave(handler.getPlayer()));
        ServerTickEvents.END_SERVER_TICK.register(ServerLogic::tick);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.TYPE,
                (payload, ctx) -> handle(ctx.player(), payload.kind(), Json.obj(payload.json())));
    }

    // ------------------------------------------------------------------ lifecycle
    private static void onJoin(ServerPlayer p) {
        PhoneProfile me = PhoneStore.get(p.getUUID(), p.getName().getString());
        LookApplier.apply(p, me);
        Net.sync(p, Json.GSON.toJson(me));
        sendPlayers(p);
        Net.event(p, "rates", ExchangeRates.json());
    }

    private static void onLeave(ServerPlayer p) {
        Call c = CALLS.get(p.getUUID());
        if (c != null) endCall(c, "ended");
        FlashlightLogic.remove(p);
        PhoneStore.flush();
    }

    private static void tick(MinecraftServer s) {
        ticks++;
        for (Call c : new ArrayList<>(CALLS.values())) {
            if (!c.active && CALLS.get(c.caller) == c && ++c.ring > RING_TICKS) endCall(c, "timeout");
        }
        if (ticks % 20 == 0) {
            for (Call c : new ArrayList<>(CALLS.values())) {
                if (!c.active || CALLS.get(c.caller) != c) continue;
                ServerPlayer a = online(c.caller), b = online(c.callee);
                boolean ok = a != null && b != null && LookApplier.hasPhone(a) && LookApplier.hasPhone(b)
                        && PhoneStore.get(c.caller, null).battery > 0f && PhoneStore.get(c.callee, null).battery > 0f;
                if (!ok) endCall(c, "ended");
            }
        }
        if (ticks % 4 == 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) FlashlightLogic.tick(p, PhoneStore.get(p.getUUID(), null));
        }
        if (ticks % 40 == 0) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                PhoneProfile me = PhoneStore.get(p.getUUID(), null);
                LookApplier.apply(p, me);
            }
        }
        if (ticks % 432000 == 0 && server != null) ExchangeRates.refreshAsync(server);
        if (ticks % 100 == 0) PhoneStore.flush();
    }

    // ------------------------------------------------------------------ helpers
    private static ServerPlayer online(UUID id) {
        return server == null ? null : server.getPlayerList().getPlayer(id);
    }

    private static UUID uuid(String s) {
        try {
            return UUID.fromString(s);
        } catch (Exception e) {
            return null;
        }
    }

    /** Pesan singkat; teks Inggris diterjemahkan di klien sesuai bahasa smartphone. */
    static void toast(ServerPlayer p, String text) {
        toast(p, text, "");
    }

    static void toast(ServerPlayer p, String text, String arg) {
        JsonObject o = new JsonObject();
        o.addProperty("text", text);
        o.addProperty("arg", arg);
        Net.event(p, "toast", o.toString());
    }

    /** Notifikasi bergaya aplikasi (banner di atas hotbar + panel notifikasi). */
    static void notifyPlayer(ServerPlayer p, PhoneProfile prof, String app, String title, String text) {
        JsonObject n = new JsonObject();
        n.addProperty("app", app);
        n.addProperty("title", title);
        n.addProperty("text", text);
        n.addProperty("tone", prof.settings.silent || prof.settings.dnd ? "" : prof.settings.tone);
        Net.event(p, "notify", n.toString());
    }

    static java.util.List<ServerPlayer> allPlayers() {
        return server == null ? java.util.List.of() : server.getPlayerList().getPlayers();
    }

    public static ServerPlayer onlinePlayer(UUID id) {
        return online(id);
    }

    public static void broadcastRates() {
        if (server == null) return;
        String json = ExchangeRates.json();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) Net.event(p, "rates", json);
    }

    private static void sendPlayers(ServerPlayer p) {
        JsonArray arr = new JsonArray();
        for (String[] e : PhoneStore.knownPlayers()) {
            if (e[0].equals(p.getUUID().toString())) continue;
            JsonObject o = new JsonObject();
            o.addProperty("uuid", e[0]);
            o.addProperty("name", e[1]);
            o.addProperty("number", Integer.parseInt(e[2]));
            UUID id = uuid(e[0]);
            o.addProperty("online", id != null && online(id) != null);
            o.addProperty("cur", id != null && PhoneStore.known(id) ? PhoneStore.get(id, null).bank.currency : "");
            o.addProperty("bank", id != null && PhoneStore.known(id) && PhoneStore.get(id, null).bank.opened);
            arr.add(o);
        }
        Net.event(p, "players", arr.toString());
    }

    private static void trimChats(PhoneProfile p) {
        for (List<PhoneProfile.Message> l : p.chats.values()) {
            while (l.size() > PhoneProfile.MAX_MESSAGES_PER_CHAT) l.remove(0);
        }
        while (p.chats.size() > PhoneProfile.MAX_CHATS) {
            String first = p.chats.keySet().iterator().next();
            p.chats.remove(first);
        }
    }

    // ------------------------------------------------------------------ actions
    private static void handle(ServerPlayer p, String type, JsonObject d) {
        PhoneProfile me = PhoneStore.get(p.getUUID(), p.getName().getString());
        switch (type) {
            case "sync" -> {
                Net.sync(p, Json.GSON.toJson(me));
                sendPlayers(p);
            }
            case "request_players" -> sendPlayers(p);
            case "hand_equip" -> HandLogic.equip(p);
            case "acct_create" -> acctCreate(p, me, d);
            case "acct_login" -> acctLogin(p, me, d);
            case "acct_logout" -> {
                me.account = "";
                PhoneStore.markDirty(me);
                Net.sync(p, Json.GSON.toJson(me));
                toast(p, "Signed out");
            }
            case "acct_backup" -> {
                if (me.account.isEmpty()) toast(p, "Sign in to a MySmapho account first");
                else {
                    AccountStore.backup(me);
                    toast(p, "Backup saved");
                }
            }
            case "factory_reset" -> factoryReset(p, me);
            case "social_feed" -> SocialLogic.sendFeed(p, me);
            case "social_post" -> SocialLogic.post(p, me, d);
            case "social_like" -> SocialLogic.like(p, me, d);
            case "social_follow" -> SocialLogic.follow(p, me, d);
            case "ai_ask" -> AiLogic.ask(server, p, me, Json.str(d, "text", ""));
            case "bank_transfer" -> BankLogic.transfer(p, me, d);
            case "bank_deposit" -> BankLogic.deposit(p, me, d);
            case "bank_withdraw" -> BankLogic.withdraw(p, me, d);
            case "bank_sync" -> {
                BankLogic.push(p, me);
                Net.event(p, "rates", ExchangeRates.json());
            }
            case "set_look" -> {
                try {
                    PhoneLook l = Json.GSON.fromJson(d, PhoneLook.class);
                    if (l == null) return;
                    l.sanitize();
                    me.look = l;
                    PhoneStore.markDirty(me);
                    LookApplier.apply(p, me);
                    Net.event(p, "look", Json.GSON.toJson(l));
                } catch (Exception ignored) {
                }
            }
            case "set_settings" -> {
                try {
                    PhoneSettings s = Json.GSON.fromJson(d, PhoneSettings.class);
                    if (s == null) return;
                    s.sanitize();
                    PhoneSettings old = me.settings;
                    me.settings = s;
                    if (old.flashlight && !s.flashlight) FlashlightLogic.remove(p);
                    if (!old.setupDone && s.setupDone) BankLogic.open(me);
                    else if (me.bank.opened && !old.region.equals(s.region)) BankLogic.changeCurrency(me, Regions.find(s.region).currency());
                    PhoneStore.markDirty(me);
                    LookApplier.apply(p, me);
                    Net.event(p, "settings", Json.GSON.toJson(s));
                    if (me.bank.opened) BankLogic.push(p, me);
                } catch (Exception ignored) {
                }
            }
            case "set_layout" -> {
                List<String> l = new ArrayList<>();
                if (d.has("layout") && d.get("layout").isJsonArray())
                    d.getAsJsonArray("layout").forEach(e -> l.add(e.getAsString()));
                PhoneProfile.fixLayout(l);
                me.layout = l;
                PhoneStore.markDirty(me);
            }
            case "battery" -> {
                me.battery = Math.max(0f, Math.min(100f, Json.num(d, "pct", 100)));
                PhoneStore.markDirty(me);
            }
            case "add_contact" -> addContact(p, me, d);
            case "remove_contact" -> {
                String id = Json.str(d, "uuid", "");
                me.contacts.removeIf(c -> c.uuid.equals(id));
                PhoneStore.markDirty(me);
                Net.event(p, "contacts", Json.GSON.toJson(me.contacts));
            }
            case "send_message" -> sendMessage(p, me, d);
            case "mark_read" -> {
                List<PhoneProfile.Message> l = me.chats.get(Json.str(d, "with", ""));
                if (l != null) {
                    for (PhoneProfile.Message m : l) m.read = true;
                    PhoneStore.markDirty(me);
                }
            }
            case "delete_chat" -> {
                me.chats.remove(Json.str(d, "with", ""));
                PhoneStore.markDirty(me);
            }
            case "save_note" -> saveNote(me, d);
            case "delete_note" -> {
                long id = Json.num(d, "id", -1);
                me.notes.removeIf(n -> n.id == id);
                PhoneStore.markDirty(me);
            }
            case "clear_calls" -> {
                me.calls.clear();
                PhoneStore.markDirty(me);
            }
            case "call_start" -> callStart(p, me, d);
            case "call_answer" -> callAnswer(p, Json.bool(d, "accept", false));
            case "call_end" -> {
                Call c = CALLS.get(p.getUUID());
                if (c != null) endCall(c, c.active ? "ended" : (c.caller.equals(p.getUUID()) ? "cancelled" : "declined"));
            }
            default -> SmartphoneMod.LOGGER.debug("Aksi tidak dikenal: {}", type);
        }
    }

    // ------------------------------------------------------------------ MySmapho account
    private static void acctCreate(ServerPlayer p, PhoneProfile me, JsonObject d) {
        String user = Json.str(d, "user", ""), pass = Json.str(d, "pass", "");
        if (!me.account.isEmpty()) {
            toast(p, "Already signed in");
            return;
        }
        if (!AccountStore.validName(user)) {
            toast(p, "Invalid username (3-16 letters, numbers, _ .)");
            return;
        }
        if (!AccountStore.validPass(pass)) {
            toast(p, "Password must be 6+ characters");
            return;
        }
        if (AccountStore.exists(user)) {
            toast(p, "Username already taken");
            return;
        }
        AccountStore.create(user, pass, p.getUUID());
        me.account = user;
        PhoneStore.markDirty(me);
        AccountStore.backup(me);
        Net.sync(p, Json.GSON.toJson(me));
        toast(p, "Account created:", user);
    }

    private static void acctLogin(ServerPlayer p, PhoneProfile me, JsonObject d) {
        String user = Json.str(d, "user", ""), pass = Json.str(d, "pass", "");
        String err = AccountStore.verify(user, pass, p.getUUID());
        if (err != null) {
            toast(p, err);
            return;
        }
        PhoneProfile b = AccountStore.loadBackup(user);
        if (b == null) {
            toast(p, "No backup found for this account");
            return;
        }
        b.normalize();
        // data perangkat dipulihkan; saldo bank, nomor, dan baterai tetap milik server (tidak bisa "di-undo")
        me.look = b.look;
        me.settings = b.settings;
        me.layout = b.layout;
        me.contacts = b.contacts;
        me.chats = b.chats;
        me.peerNames = b.peerNames;
        me.calls = b.calls;
        me.notes = b.notes;
        me.account = AccountStore.exists(user) ? user : "";
        me.normalize();
        if (me.settings.setupDone && !me.bank.opened) BankLogic.open(me);
        PhoneStore.markDirty(me);
        LookApplier.apply(p, me);
        Net.sync(p, Json.GSON.toJson(me));
        toast(p, "Signed in:", user);
    }

    private static void factoryReset(ServerPlayer p, PhoneProfile me) {
        AccountStore.backup(me);
        PhoneProfile n = new PhoneProfile();
        n.uuid = me.uuid;
        n.name = me.name;
        n.number = me.number;
        n.bank = me.bank;
        n.battery = me.battery;
        n.normalize();
        PhoneStore.replace(p.getUUID(), n);
        LookApplier.apply(p, n);
        Net.sync(p, Json.GSON.toJson(n));
        toast(p, "Device reset");
    }

    private static void addContact(ServerPlayer p, PhoneProfile me, JsonObject d) {
        UUID id = uuid(Json.str(d, "uuid", ""));
        if (id == null || id.equals(p.getUUID()) || !PhoneStore.known(id)) return;
        if (me.contacts.size() >= PhoneProfile.MAX_CONTACTS) {
            toast(p, "Contact list is full");
            return;
        }
        for (PhoneProfile.Contact c : me.contacts) if (c.uuid.equals(id.toString())) return;
        PhoneProfile.Contact c = new PhoneProfile.Contact();
        c.uuid = id.toString();
        c.name = PhoneStore.nameOf(id);
        me.contacts.add(c);
        PhoneStore.markDirty(me);
        Net.event(p, "contacts", Json.GSON.toJson(me.contacts));
    }

    private static void saveNote(PhoneProfile me, JsonObject d) {
        long id = Json.num(d, "id", 0);
        PhoneProfile.Note note = null;
        for (PhoneProfile.Note n : me.notes) if (n.id == id) note = n;
        if (note == null) {
            if (me.notes.size() >= PhoneProfile.MAX_NOTES) return;
            note = new PhoneProfile.Note();
            note.id = System.currentTimeMillis() * 10 + (++idCounter % 10);
            me.notes.add(note);
        }
        String title = Json.str(d, "title", "");
        note.title = title.length() > 40 ? title.substring(0, 40) : title;
        note.lines = new ArrayList<>();
        if (d.has("lines") && d.get("lines").isJsonArray()) {
            for (var e : d.getAsJsonArray("lines")) {
                if (note.lines.size() >= 12) break;
                String s = e.getAsString();
                note.lines.add(s.length() > 80 ? s.substring(0, 80) : s);
            }
        }
        note.time = System.currentTimeMillis();
        PhoneStore.markDirty(me);
    }

    // ------------------------------------------------------------------ messages
    private static void sendMessage(ServerPlayer p, PhoneProfile me, JsonObject d) {
        UUID to = uuid(Json.str(d, "to", ""));
        String text = Json.str(d, "text", "").trim();
        if (to == null || text.isEmpty() || text.length() > 200 || to.equals(p.getUUID()) || !PhoneStore.known(to)) return;
        if (!LookApplier.hasPhone(p) || me.battery <= 0f) {
            toast(p, "Phone unavailable or battery empty");
            return;
        }
        if (me.settings.airplane) {
            toast(p, "Airplane mode is on");
            return;
        }
        PhoneProfile other = PhoneStore.get(to, null);
        long now = System.currentTimeMillis();

        PhoneProfile.Message mine = new PhoneProfile.Message();
        mine.id = now * 10 + (++idCounter % 10);
        mine.from = me.uuid;
        mine.text = text;
        mine.time = now;
        mine.read = true;
        PhoneProfile.Message theirs = new PhoneProfile.Message();
        theirs.id = mine.id;
        theirs.from = me.uuid;
        theirs.text = text;
        theirs.time = now;
        theirs.read = false;

        List<PhoneProfile.Message> a = me.chats.remove(to.toString());
        if (a == null) a = new ArrayList<>();
        a.add(mine);
        me.chats.put(to.toString(), a);
        me.peerNames.put(to.toString(), other.name);

        List<PhoneProfile.Message> b = other.chats.remove(me.uuid);
        if (b == null) b = new ArrayList<>();
        b.add(theirs);
        other.chats.put(me.uuid, b);
        other.peerNames.put(me.uuid, me.name);
        trimChats(me);
        trimChats(other);
        PhoneStore.markDirty(me);
        PhoneStore.markDirty(other);

        Net.event(p, "msg", msgJson(to.toString(), other.name, mine));
        ServerPlayer rp = online(to);
        if (rp != null) {
            Net.event(rp, "msg", msgJson(me.uuid, me.name, theirs));
            if (LookApplier.hasPhone(rp) && other.battery > 0f && !other.settings.airplane) {
                notifyPlayer(rp, other, "messages", me.name, text);
            }
        }
    }

    private static String msgJson(String peer, String peerName, PhoneProfile.Message m) {
        JsonObject o = new JsonObject();
        o.addProperty("peer", peer);
        o.addProperty("name", peerName);
        o.add("msg", Json.GSON.toJsonTree(m));
        return o.toString();
    }

    // ------------------------------------------------------------------ calls
    private static void callEvent(ServerPlayer p, String state, UUID other, int seconds) {
        if (p == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("state", state);
        o.addProperty("uuid", other.toString());
        o.addProperty("name", PhoneStore.nameOf(other));
        o.addProperty("seconds", seconds);
        o.addProperty("voice", CallVoiceBridge.voiceAvailable);
        Call cc = CALLS.get(p.getUUID());
        o.addProperty("video", cc != null && cc.video);
        PhoneProfile pp = PhoneStore.get(p.getUUID(), null);
        o.addProperty("tone", pp.settings.silent ? "" : pp.settings.tone);
        Net.event(p, "call", o.toString());
    }

    private static void addCallRecord(UUID owner, UUID other, String type, int seconds) {
        PhoneProfile pp = PhoneStore.get(owner, null);
        PhoneProfile.CallRecord r = new PhoneProfile.CallRecord();
        r.uuid = other.toString();
        r.name = PhoneStore.nameOf(other);
        r.type = type;
        r.time = System.currentTimeMillis();
        r.seconds = seconds;
        pp.calls.add(r);
        while (pp.calls.size() > 50) pp.calls.remove(0);
        PhoneStore.markDirty(pp);
        ServerPlayer sp = online(owner);
        if (sp != null) Net.event(sp, "calls", Json.GSON.toJson(pp.calls));
    }

    private static void callStart(ServerPlayer p, PhoneProfile me, JsonObject d) {
        UUID to = uuid(Json.str(d, "to", ""));
        if (to == null) {
            int number = (int) Json.num(d, "number", 0);
            to = PhoneStore.byNumber(number);
        }
        if (to == null || to.equals(p.getUUID()) || !PhoneStore.known(to)) {
            toast(p, "Number not registered");
            return;
        }
        if (!LookApplier.hasPhone(p) || me.battery <= 0f) return;
        if (CALLS.containsKey(p.getUUID())) return;
        ServerPlayer t = online(to);
        PhoneProfile tp = PhoneStore.get(to, null);
        if (me.settings.airplane) {
            toast(p, "Airplane mode is on");
            return;
        }
        if (t == null || !LookApplier.hasPhone(t) || tp.battery <= 0f || tp.settings.airplane) {
            addCallRecord(p.getUUID(), to, "out", 0);
            addCallRecord(to, p.getUUID(), "missed", 0);
            callEvent(p, "unreachable", to, 0);
            return;
        }
        if (CALLS.containsKey(to)) {
            callEvent(p, "busy", to, 0);
            return;
        }
        Call c = new Call(p.getUUID(), to);
        c.video = Json.bool(d, "video", false);
        CALLS.put(p.getUUID(), c);
        CALLS.put(to, c);
        callEvent(p, "outgoing", to, 0);
        callEvent(t, "incoming", p.getUUID(), 0);
    }

    private static void callAnswer(ServerPlayer p, boolean accept) {
        Call c = CALLS.get(p.getUUID());
        if (c == null || c.active || !c.callee.equals(p.getUUID())) return;
        if (!accept) {
            endCall(c, "declined");
            return;
        }
        c.active = true;
        c.startMs = System.currentTimeMillis();
        CallVoiceBridge.setActive(c.caller, c.callee);
        callEvent(online(c.caller), "active", c.callee, 0);
        callEvent(p, "active", c.caller, 0);
    }

    private static void endCall(Call c, String reason) {
        CALLS.remove(c.caller);
        CALLS.remove(c.callee);
        CallVoiceBridge.clear(c.caller, c.callee);
        int secs = c.active ? (int) ((System.currentTimeMillis() - c.startMs) / 1000) : 0;
        boolean answered = c.active || "declined".equals(reason);
        addCallRecord(c.caller, c.callee, "out", secs);
        addCallRecord(c.callee, c.caller, answered ? "in" : "missed", secs);
        callEvent(online(c.caller), reason, c.callee, secs);
        callEvent(online(c.callee), reason, c.caller, secs);
    }

    public static int appSlots() {
        return Apps.SLOTS;
    }
}

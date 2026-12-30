package com.smartphonemod.server;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.net.Net;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** MySmapho Social: status singkat (140 karakter), suka, ikuti pemain; notifikasi untuk yang diikuti. */
public final class SocialLogic {
    public static class Post {
        public long id;
        public String uuid = "";
        public String name = "";
        public String text = "";
        public long time;
        public List<String> likes = new ArrayList<>();
    }

    public static class Data {
        public List<Post> posts = new ArrayList<>();
        public long nextId = 1;
    }

    private static Data data = new Data();
    private static Path file;
    private static boolean dirty;
    private static final Map<UUID, Long> LAST_POST = new HashMap<>();

    private SocialLogic() {}

    public static void start(Path root) {
        file = root.resolve("social.json");
        data = new Data();
        try {
            if (Files.exists(file)) {
                Data d = Json.parse(Files.readString(file), Data.class);
                if (d != null && d.posts != null) data = d;
            }
        } catch (IOException e) {
            SmartphoneMod.LOGGER.error("Gagal memuat social.json", e);
        }
    }

    public static void flush() {
        if (!dirty || file == null) return;
        try {
            Files.writeString(file, Json.GSON.toJson(data));
            dirty = false;
        } catch (IOException e) {
            SmartphoneMod.LOGGER.error("Gagal menyimpan social.json", e);
        }
    }

    private static JsonObject toJson(Post p, String viewer) {
        JsonObject o = new JsonObject();
        o.addProperty("id", p.id);
        o.addProperty("uuid", p.uuid);
        o.addProperty("name", p.name);
        o.addProperty("text", p.text);
        o.addProperty("time", p.time);
        o.addProperty("likes", p.likes.size());
        o.addProperty("liked", p.likes.contains(viewer));
        return o;
    }

    public static void sendFeed(ServerPlayer p, PhoneProfile me) {
        JsonArray feed = new JsonArray(), all = new JsonArray(), following = new JsonArray();
        me.following.forEach(following::add);
        for (int i = data.posts.size() - 1; i >= 0 && (feed.size() < 40 || all.size() < 40); i--) {
            Post post = data.posts.get(i);
            if (all.size() < 40) all.add(toJson(post, me.uuid));
            if (feed.size() < 40 && (post.uuid.equals(me.uuid) || me.following.contains(post.uuid))) feed.add(toJson(post, me.uuid));
        }
        JsonObject o = new JsonObject();
        o.add("feed", feed);
        o.add("all", all);
        o.add("following", following);
        Net.event(p, "social", o.toString());
    }

    public static void post(ServerPlayer p, PhoneProfile me, JsonObject d) {
        if (!me.settings.setupDone || me.settings.airplane) {
            ServerLogic.toast(p, me.settings.airplane ? "Airplane mode is on" : "Finish the device setup first");
            return;
        }
        String text = Json.str(d, "text", "").replaceAll("\\p{Cntrl}", " ").trim();
        if (text.isEmpty() || text.length() > 140) return;
        long now = System.currentTimeMillis();
        if (now - LAST_POST.getOrDefault(p.getUUID(), 0L) < 3000) {
            ServerLogic.toast(p, "Slow down a little");
            return;
        }
        LAST_POST.put(p.getUUID(), now);
        Post post = new Post();
        post.id = data.nextId++;
        post.uuid = me.uuid;
        post.name = me.name;
        post.text = text;
        post.time = now;
        data.posts.add(post);
        while (data.posts.size() > 400) data.posts.remove(0);
        dirty = true;
        sendFeed(p, me);
        for (ServerPlayer q : new ArrayList<>(ServerLogic.allPlayers())) {
            if (q == p) continue;
            PhoneProfile qp = PhoneStore.get(q.getUUID(), null);
            if (qp.following.contains(me.uuid) && !qp.settings.airplane && qp.battery > 0f && LookApplier.hasPhone(q)) {
                ServerLogic.notifyPlayer(q, qp, "social", me.name, text);
            }
        }
    }

    public static void like(ServerPlayer p, PhoneProfile me, JsonObject d) {
        long id = Json.num(d, "id", -1);
        for (Post post : data.posts) {
            if (post.id != id) continue;
            if (!post.likes.remove(me.uuid)) post.likes.add(me.uuid);
            dirty = true;
            sendFeed(p, me);
            return;
        }
    }

    public static void follow(ServerPlayer p, PhoneProfile me, JsonObject d) {
        String target = Json.str(d, "uuid", "");
        boolean on = Json.bool(d, "on", true);
        try {
            UUID u = UUID.fromString(target);
            if (u.equals(p.getUUID()) || !PhoneStore.known(u)) return;
        } catch (IllegalArgumentException e) {
            return;
        }
        if (on) {
            if (!me.following.contains(target) && me.following.size() < 200) me.following.add(target);
        } else {
            me.following.remove(target);
        }
        PhoneStore.markDirty(me);
        sendFeed(p, me);
    }
}

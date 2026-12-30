package com.smartphonemod.server;

import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Penyimpanan permanen per pemain: &lt;dunia&gt;/smartphone_mod/players/&lt;uuid&gt;.json
 * plus directory.json (daftar semua pemain yang pernah join + nomor telepon).
 */
public final class PhoneStore {
    public static class Directory {
        public Map<String, String> names = new LinkedHashMap<>();
        public Map<String, Integer> numbers = new LinkedHashMap<>();
    }

    private static final Map<UUID, PhoneProfile> CACHE = new HashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();
    private static final Map<Integer, String> BY_NUMBER = new HashMap<>();
    private static Directory dir = new Directory();
    private static boolean dirDirty;
    private static Path root;

    private PhoneStore() {}

    public static void start(MinecraftServer server) {
        // COMPAT: jika getWorldPath/LevelResource berubah, cukup ubah baris ini.
        root = server.getWorldPath(LevelResource.ROOT).resolve("smartphone_mod");
        AccountStore.start(root);
        SocialLogic.start(root);
        CACHE.clear();
        DIRTY.clear();
        BY_NUMBER.clear();
        dir = new Directory();
        try {
            Files.createDirectories(root.resolve("players"));
            Path f = root.resolve("directory.json");
            if (Files.exists(f)) {
                Directory d = Json.parse(Files.readString(f), Directory.class);
                if (d != null) dir = d;
            }
        } catch (IOException e) {
            SmartphoneMod.LOGGER.error("Gagal memuat data smartphone", e);
        }
        if (dir.names == null) dir.names = new LinkedHashMap<>();
        if (dir.numbers == null) dir.numbers = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> e : dir.numbers.entrySet()) BY_NUMBER.put(e.getValue(), e.getKey());
    }

    public static void stop() {
        flush();
        CACHE.clear();
    }

    public static Path root() {
        return root;
    }

    public static boolean known(UUID id) {
        return dir.names.containsKey(id.toString());
    }

    public static String nameOf(UUID id) {
        return dir.names.getOrDefault(id.toString(), "Player");
    }

    public static UUID byNumber(int number) {
        String s = BY_NUMBER.get(number);
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static List<String[]> knownPlayers() {
        List<String[]> out = new ArrayList<>();
        for (Map.Entry<String, String> e : dir.names.entrySet())
            out.add(new String[]{e.getKey(), e.getValue(), String.valueOf(dir.numbers.getOrDefault(e.getKey(), 0))});
        return out;
    }

    /** Ambil (atau buat) profil. nameHint boleh null untuk pemain offline. */
    public static PhoneProfile get(UUID id, String nameHint) {
        String key = id.toString();
        PhoneProfile p = CACHE.get(id);
        if (p == null) {
            Path f = root.resolve("players").resolve(key + ".json");
            if (Files.exists(f)) {
                try {
                    p = Json.parse(Files.readString(f), PhoneProfile.class);
                } catch (IOException e) {
                    SmartphoneMod.LOGGER.error("Gagal membaca {}", f, e);
                }
            }
            if (p == null) p = new PhoneProfile();
            p.uuid = key;
            if (p.name == null) p.name = "";
            p.normalize();
            CACHE.put(id, p);
            DIRTY.add(id);
        }
        if (nameHint != null && !nameHint.isEmpty()) {
            if (!nameHint.equals(dir.names.get(key))) dirDirty = true;
            p.name = nameHint;
            dir.names.put(key, nameHint);
        } else if (p.name.isEmpty()) {
            p.name = dir.names.getOrDefault(key, "Player");
        }
        Integer n = dir.numbers.get(key);
        if (n == null) {
            int cand = 100000 + Math.floorMod(id.hashCode(), 900000);
            while (BY_NUMBER.containsKey(cand)) cand = cand >= 999999 ? 100000 : cand + 1;
            n = cand;
            dir.numbers.put(key, n);
            BY_NUMBER.put(n, key);
            dirDirty = true;
        }
        p.number = n;
        return p;
    }

    /** Mengganti profil di memori (factory reset). */
    public static void replace(UUID id, PhoneProfile p) {
        CACHE.put(id, p);
        DIRTY.add(id);
    }

    public static void markDirty(PhoneProfile p) {
        try {
            DIRTY.add(UUID.fromString(p.uuid));
        } catch (IllegalArgumentException ignored) {
        }
    }

    public static void flush() {
        if (root == null) return;
        for (UUID id : new ArrayList<>(DIRTY)) {
            PhoneProfile p = CACHE.get(id);
            if (p == null) continue;
            try {
                Files.writeString(root.resolve("players").resolve(id + ".json"), Json.PRETTY.toJson(p));
                AccountStore.backup(p);
            } catch (IOException e) {
                SmartphoneMod.LOGGER.error("Gagal menyimpan profil {}", id, e);
            }
        }
        DIRTY.clear();
        SocialLogic.flush();
        if (dirDirty) {
            try {
                Files.writeString(root.resolve("directory.json"), Json.PRETTY.toJson(dir));
                dirDirty = false;
            } catch (IOException e) {
                SmartphoneMod.LOGGER.error("Gagal menyimpan directory.json", e);
            }
        }
    }
}

package com.smartphonemod.server;

import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.LockUtil;
import com.smartphonemod.data.PhoneProfile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Akun MySmapho (seperti akun Google, tetapi per server/dunia): nama pengguna + sandi (hash bersalt),
 * terikat ke satu pemain (UUID). Setiap profil yang masuk ke akun dicadangkan otomatis ke
 * &lt;dunia&gt;/smartphone_mod/backups/&lt;akun&gt;.json dan bisa dipulihkan di perangkat baru.
 */
public final class AccountStore {
    public static class Account {
        public String username = "";
        public String salt = "";
        public String hash = "";
        public String owner = "";
        public long created;
    }

    public static class Accounts {
        public Map<String, Account> byName = new LinkedHashMap<>();
    }

    private static final int ITER = 20000;
    private static Accounts data = new Accounts();
    private static Path root;

    private AccountStore() {}

    public static void start(Path base) {
        root = base;
        data = new Accounts();
        try {
            Files.createDirectories(root.resolve("backups"));
            Path f = root.resolve("accounts.json");
            if (Files.exists(f)) {
                Accounts a = Json.parse(Files.readString(f), Accounts.class);
                if (a != null && a.byName != null) data = a;
            }
        } catch (IOException e) {
            SmartphoneMod.LOGGER.error("Gagal memuat akun MySmapho", e);
        }
    }

    private static void save() {
        if (root == null) return;
        try {
            Files.writeString(root.resolve("accounts.json"), Json.PRETTY.toJson(data));
        } catch (IOException e) {
            SmartphoneMod.LOGGER.error("Gagal menyimpan akun MySmapho", e);
        }
    }

    public static boolean validName(String u) {
        return u != null && u.matches("[A-Za-z0-9_.]{3,16}");
    }

    public static boolean validPass(String p) {
        return p != null && p.length() >= 6 && p.length() <= 64;
    }

    private static String key(String u) {
        return u.toLowerCase(Locale.ROOT);
    }

    public static boolean exists(String u) {
        return data.byName.containsKey(key(u));
    }

    public static void create(String u, String pass, UUID owner) {
        Account a = new Account();
        a.username = u;
        a.salt = LockUtil.newSalt();
        a.hash = LockUtil.hash(pass, a.salt, ITER);
        a.owner = owner.toString();
        a.created = System.currentTimeMillis();
        data.byName.put(key(u), a);
        save();
    }

    /** null jika benar; selain itu kunci pesan kesalahan (teks Inggris). */
    public static String verify(String u, String pass, UUID player) {
        Account a = data.byName.get(key(u));
        if (a == null || !LockUtil.hash(pass, a.salt, ITER).equals(a.hash)) return "Wrong username or password";
        if (!a.owner.equals(player.toString())) return "This account belongs to another player";
        return null;
    }

    public static void backup(PhoneProfile p) {
        if (root == null || p.account == null || p.account.isEmpty() || !exists(p.account)) return;
        try {
            Files.writeString(root.resolve("backups").resolve(key(p.account) + ".json"), Json.PRETTY.toJson(p));
        } catch (IOException e) {
            SmartphoneMod.LOGGER.error("Gagal mencadangkan akun {}", p.account, e);
        }
    }

    public static PhoneProfile loadBackup(String u) {
        if (root == null) return null;
        try {
            Path f = root.resolve("backups").resolve(key(u) + ".json");
            return Files.exists(f) ? Json.parse(Files.readString(f), PhoneProfile.class) : null;
        } catch (IOException e) {
            return null;
        }
    }
}

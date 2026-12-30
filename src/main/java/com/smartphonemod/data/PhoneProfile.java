package com.smartphonemod.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Seluruh data satu pemain. Disimpan server per UUID dan disalin ke klien pemilik. */
public class PhoneProfile {
    public static final int MAX_MESSAGES_PER_CHAT = 60;
    public static final int MAX_CHATS = 40;
    public static final int MAX_NOTES = 30;
    public static final int MAX_CONTACTS = 60;

    public static class Contact {
        public String uuid = "";
        public String name = "";
    }

    public static class Message {
        public long id;
        public String from = "";
        public String text = "";
        public long time;
        public boolean read;
    }

    public static class CallRecord {
        public String uuid = "";
        public String name = "";
        /** in | out | missed */
        public String type = "out";
        public long time;
        public int seconds;
    }

    public static class Note {
        public long id;
        public String title = "";
        public List<String> lines = new ArrayList<>();
        public long time;
    }

    /** Transaksi bank. amount dalam minor units mata uang akun. */
    public static class Tx {
        public long id;
        public long time;
        /** in | out | deposit | withdraw | bonus | convert */
        public String kind = "in";
        public long amount;
        public String peer = "";
        public String note = "";
    }

    public static class Bank {
        public boolean opened;
        public String currency = "USD";
        public long balance;
        public List<Tx> tx = new ArrayList<>();
    }

    public String uuid = "";
    public String name = "";
    public int number;
    public float battery = 100f;
    public PhoneLook look = new PhoneLook();
    /** Barang toko yang dibeli ("color:silver"); dikelola server seperti saldo. */
    public List<String> owned = new ArrayList<>();
    public PhoneSettings settings = new PhoneSettings();
    public List<String> layout = new ArrayList<>();
    public List<Contact> contacts = new ArrayList<>();
    public Map<String, List<Message>> chats = new LinkedHashMap<>();
    public Map<String, String> peerNames = new LinkedHashMap<>();
    public List<CallRecord> calls = new ArrayList<>();
    public List<Note> notes = new ArrayList<>();
    public Bank bank = new Bank();
    /** UUID pemain yang diikuti di aplikasi Social. */
    public List<String> following = new ArrayList<>();
    /** Nama akun MySmapho yang sedang masuk (kosong = tidak masuk). */
    public String account = "";

    public boolean owns(Shop.Item i) {
        return i != null && (i.usd() == 0 || owned.contains(i.key()));
    }

    /** Memperbaiki data yang rusak/kurang setelah dimuat. */
    public void normalize() {
        if (look == null) look = new PhoneLook();
        if (owned == null) owned = new ArrayList<>();
        if (settings == null) settings = new PhoneSettings();
        if (layout == null) layout = new ArrayList<>();
        if (contacts == null) contacts = new ArrayList<>();
        if (chats == null) chats = new LinkedHashMap<>();
        if (peerNames == null) peerNames = new LinkedHashMap<>();
        if (calls == null) calls = new ArrayList<>();
        if (notes == null) notes = new ArrayList<>();
        if (account == null) account = "";
        if (following == null) following = new ArrayList<>();
        if (bank == null) bank = new Bank();
        if (bank.tx == null) bank.tx = new ArrayList<>();
        if (!Regions.CURRENCIES.containsKey(bank.currency)) bank.currency = "USD";
        look.sanitize();
        if (!owns(Shop.find("color", look.color))) look.color = "graphite";
        if (!owns(Shop.find("camera", look.camera))) look.camera = "triple";
        settings.sanitize();
        battery = Math.max(0f, Math.min(100f, battery));
        fixLayout(layout);
    }

    public static void fixLayout(List<String> layout) {
        List<String> out = new ArrayList<>();
        for (String s : layout) {
            if (s != null && Apps.IDS.contains(s) && !out.contains(s) && out.size() < Apps.SLOTS) out.add(s);
            else if (s != null && s.isEmpty() && out.size() < Apps.SLOTS) out.add("");
        }
        while (out.size() < Apps.SLOTS) out.add("");
        for (String id : Apps.IDS) {
            if (!out.contains(id)) {
                int free = out.indexOf("");
                if (free >= 0) out.set(free, id);
            }
        }
        layout.clear();
        layout.addAll(out);
    }

    public int unreadMessages() {
        int n = 0;
        for (Map.Entry<String, List<Message>> e : chats.entrySet())
            for (Message m : e.getValue()) if (!m.read && !m.from.equals(uuid)) n++;
        return n;
    }

    public int missedCalls() {
        int n = 0;
        for (CallRecord c : calls) if ("missed".equals(c.type)) n++;
        return n;
    }

    public String nameOf(String id) {
        for (Contact c : contacts) if (c.uuid.equals(id)) return c.name;
        String n = peerNames.get(id);
        return n == null ? "Tidak dikenal" : n;
    }
}

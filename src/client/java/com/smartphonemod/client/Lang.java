package com.smartphonemod.client;

import com.google.gson.reflect.TypeToken;
import com.smartphonemod.SmartphoneMod;
import com.smartphonemod.data.Json;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Terjemahan UI smartphone (terpisah dari bahasa game). Kunci = teks Inggris, jadi bahasa default (en)
 * tidak butuh file. Bahasa lain = assets/smartphone_mod/phone_lang/&lt;kode&gt;.json (kunci Inggris -&gt; terjemahan).
 * Menambah bahasa: buat file JSON baru lalu tambahkan kodenya ke AVAILABLE.
 */
public final class Lang {
    /** {kode, nama asli} - hanya bahasa yang file terjemahannya ada di jar. */
    public static final List<String[]> AVAILABLE = List.of(
            new String[]{"en", "English"},
            new String[]{"id", "Bahasa Indonesia"},
            new String[]{"ms", "Bahasa Melayu"},
            new String[]{"es", "Espa\u00f1ol"});

    private static String current = "en";
    private static Map<String, String> table = new HashMap<>();

    private Lang() {}

    public static String current() {
        return current;
    }

    public static boolean has(String code) {
        for (String[] l : AVAILABLE) if (l[0].equals(code)) return true;
        return false;
    }

    public static void set(String code) {
        if (!has(code)) code = "en";
        if (code.equals(current) && (!table.isEmpty() || code.equals("en"))) return;
        current = code;
        table = new HashMap<>();
        if (code.equals("en")) return;
        try (InputStream in = Lang.class.getResourceAsStream("/assets/smartphone_mod/phone_lang/" + code + ".json")) {
            if (in == null) return;
            Map<String, String> m = Json.GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8),
                    new TypeToken<Map<String, String>>() {}.getType());
            if (m != null) table = m;
        } catch (Exception e) {
            SmartphoneMod.LOGGER.warn("Gagal memuat bahasa {}", code, e);
        }
    }

    /** Terjemahkan teks Inggris; jika tidak ada terjemahan, kembalikan teks aslinya. */
    public static String t(String english) {
        if (english == null) return "";
        String s = table.get(english);
        return s == null ? english : s;
    }
}

package com.smartphonemod.data;

import java.util.List;

/** Daftar ID aplikasi bawaan (dipakai server untuk validasi layout). */
public final class Apps {
    public static final List<String> IDS = List.of(
            "phone", "messages", "camera", "gallery", "browser",
            "music", "maps", "notes", "calculator", "settings", "bank", "social", "games", "chatgjls");
    public static final int SLOTS_PER_PAGE = 16;
    public static final int PAGES = 2;
    public static final int SLOTS = SLOTS_PER_PAGE * PAGES;

    private Apps() {}
}

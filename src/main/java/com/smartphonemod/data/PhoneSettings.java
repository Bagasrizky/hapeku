package com.smartphonemod.data;

import java.util.List;

/** Pengaturan perangkat (tema, ikon, wallpaper, nada). */
public class PhoneSettings {
    public static final List<String> LOCK_TYPES = List.of("swipe", "pattern", "pin", "password");
    public static final List<String> ICON_SHAPES = List.of("circle", "squircle", "square");
    /** id -> sound event vanilla */
    public static final List<String> TONES = List.of("bell", "chime", "harp", "orb", "amethyst", "villager");
    public static final String[] TONE_NAMES = {"Bell", "Chime", "Harp", "Orb", "Crystal", "Villager"};
    /** [atas, bawah] gradien wallpaper preset */
    public static final int[][] WALLPAPERS = {
            {0x1E3A8A, 0x0F172A}, {0xF97316, 0x7C2D12}, {0x10B981, 0x064E3B}, {0xEC4899, 0x4C1D95},
            {0x38BDF8, 0x1E293B}, {0xFDE68A, 0xF59E0B}, {0x111827, 0x000000}, {0xA78BFA, 0x312E81}};

    public String deviceName = "Smartphone";
    public boolean darkTheme = true;
    public String iconShape = "squircle";
    public boolean customIconColor = false;
    public int iconColor = 0x3B82F6;
    public int wallpaper = 0;
    /** nama file foto (di folder screenshots) untuk wallpaper; kosong = pakai preset */
    public String wallpaperPhoto = "";
    public int wallpaperLock = 6;
    public String wallpaperLockPhoto = "";
    public String tone = "bell";
    public boolean silent = false;
    public String language = "en";
    public String region = "US";
    public boolean setupDone = false;
    public boolean flashlight = false;
    public boolean dnd = false;
    public boolean airplane = false;
    /** Tampilkan layar langsung (HUD) di atas HP yang dipegang (first person). */
    public boolean heldScreen = true;
    /** swipe | pattern | pin | password; rahasia disimpan sebagai hash bersalt. */
    public String lockType = "swipe";
    public String lockSalt = "";
    public String lockHash = "";

    private static String fileName(String n) {
        return n == null || n.length() > 80 || n.contains("/") || n.contains("\\") ? "" : n;
    }

    public void sanitize() {
        if (deviceName == null) deviceName = "Smartphone";
        deviceName = deviceName.replaceAll("[^\\p{L}\\p{N} _\\-.]", "").trim();
        if (deviceName.isEmpty()) deviceName = "Smartphone";
        if (deviceName.length() > 20) deviceName = deviceName.substring(0, 20);
        if (!ICON_SHAPES.contains(iconShape)) iconShape = "squircle";
        if (!TONES.contains(tone)) tone = "bell";
        if (language == null || !language.matches("[a-z]{2,3}")) language = "en";
        if (region == null || !Regions.valid(region)) region = "US";
        if (lockType == null || !LOCK_TYPES.contains(lockType)) lockType = "swipe";
        if (lockSalt == null || !lockSalt.matches("[0-9a-f]{0,32}")) lockSalt = "";
        if (lockHash == null || !lockHash.matches("[0-9a-f]{0,64}")) lockHash = "";
        if (lockHash.isEmpty() || lockSalt.isEmpty()) {
            lockType = "swipe";
            lockHash = "";
            lockSalt = "";
        }
        iconColor &= 0xFFFFFF;
        wallpaper = Math.floorMod(wallpaper, WALLPAPERS.length);
        wallpaperPhoto = fileName(wallpaperPhoto);
        wallpaperLock = Math.floorMod(wallpaperLock, WALLPAPERS.length);
        wallpaperLockPhoto = fileName(wallpaperLockPhoto);
    }
}

package com.smartphonemod.data;

import java.util.List;

/**
 * Tampilan fisik smartphone. Disimpan per pemain dan diterapkan ke komponen
 * custom_model_data pada ItemStack sehingga model 3D benar-benar berubah.
 *
 * custom_model_data.colors  : [0 body, 1 frame, 2 tombol, 3 kamera, 4 layar, 5 aksen, 6 casing]
 * custom_model_data.strings : [0 bentuk frame, 1 desain kamera, 2 material, 3 aksen, 4 casing]
 */
public class PhoneLook {
    public static final List<String> MATERIALS = List.of("matte", "glossy", "metallic", "glass", "gradient", "carbon");
    public static final List<String> FRAMES = List.of("round", "flat", "bold");
    public static final List<String> CAMERAS = List.of("single", "dual", "triple");
    public static final List<String> ACCENTS = List.of("none", "stripe", "dots", "stars", "logo");
    public static final List<String> CASES = List.of("none", "bumper", "clear");

    public static final int[] SWATCHES = {
            0xF2F2F2, 0x1B1F27, 0x3B82F6, 0x22C55E, 0xEF4444, 0xF59E0B, 0xA855F7, 0xEC4899,
            0x14B8A6, 0xE8C7A0, 0x94A3B8, 0xC8CDD6, 0xB76E79, 0x0F172A, 0xFFD166, 0x64748B};

    public int bodyColor = 0x3B82F6;
    public int frameColor = 0xC8CDD6;
    public int buttonColor = 0xC8CDD6;
    public int cameraColor = 0x20242C;
    public int screenColor = 0xFFFFFF;
    public int accentColor = 0xFFD166;
    public int caseColor = 0x1B1F27;

    public String material = "matte";
    public String frameShape = "round";
    public String cameraDesign = "dual";
    public String accent = "none";
    public String caseStyle = "none";

    public void sanitize() {
        bodyColor &= 0xFFFFFF; frameColor &= 0xFFFFFF; buttonColor &= 0xFFFFFF; cameraColor &= 0xFFFFFF;
        screenColor &= 0xFFFFFF; accentColor &= 0xFFFFFF; caseColor &= 0xFFFFFF;
        if (!MATERIALS.contains(material)) material = "matte";
        if (!FRAMES.contains(frameShape)) frameShape = "round";
        if (!CAMERAS.contains(cameraDesign)) cameraDesign = "dual";
        if (!ACCENTS.contains(accent)) accent = "none";
        if (!CASES.contains(caseStyle)) caseStyle = "none";
    }

    private static int argb(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public List<Integer> colors() {
        return List.of(argb(bodyColor), argb(frameColor), argb(buttonColor), argb(cameraColor),
                argb(screenColor), argb(accentColor), argb(caseColor));
    }

    public List<String> strings() {
        return List.of(frameShape, cameraDesign, material, accent, caseStyle);
    }

    public PhoneLook copy() {
        PhoneLook l = Json.parse(Json.GSON.toJson(this), PhoneLook.class);
        return l == null ? new PhoneLook() : l;
    }

    /** Preset tampilan lengkap. */
    public static PhoneLook preset(int i) {
        PhoneLook l = new PhoneLook();
        switch (Math.floorMod(i, 6)) {
            case 0 -> { }
            case 1 -> { l.bodyColor = 0x1B1F27; l.frameColor = 0x3A3F4B; l.buttonColor = 0x3A3F4B; l.material = "carbon"; l.accent = "stripe"; l.accentColor = 0xEF4444; }
            case 2 -> { l.bodyColor = 0xEC4899; l.frameColor = 0xE8C7A0; l.buttonColor = 0xE8C7A0; l.material = "glossy"; l.frameShape = "flat"; l.cameraDesign = "triple"; }
            case 3 -> { l.bodyColor = 0xB76E79; l.frameColor = 0xE8C7A0; l.buttonColor = 0xE8C7A0; l.material = "metallic"; l.accent = "stars"; l.accentColor = 0xF2F2F2; }
            case 4 -> { l.bodyColor = 0x14B8A6; l.frameColor = 0xF2F2F2; l.material = "gradient"; l.frameShape = "bold"; l.cameraDesign = "single"; l.caseStyle = "clear"; l.caseColor = 0xF2F2F2; }
            default -> { l.bodyColor = 0xA855F7; l.frameColor = 0x94A3B8; l.material = "glass"; l.accent = "logo"; l.accentColor = 0xF2F2F2; l.caseStyle = "bumper"; l.caseColor = 0x0F172A; }
        }
        return l;
    }

    public static final String[] PRESET_NAMES = {"Classic", "Carbon", "Pink Gloss", "Rose Gold", "Mint", "Galaxy"};
}

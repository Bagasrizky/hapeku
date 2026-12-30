package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.compat.PhotoTextures;
import com.smartphonemod.client.compat.SoundCompat;
import com.smartphonemod.client.ui.ColorPicker;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.PhonePreview;
import com.smartphonemod.client.ui.SecretInput;
import com.smartphonemod.data.LockUtil;
import com.google.gson.JsonObject;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneLook;
import com.smartphonemod.data.PhoneSettings;
import com.smartphonemod.data.Regions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings: Tampilan fisik (warna RGB/HEX + preset, material, bentuk frame, kamera, aksen, casing),
 * Layar (tema, wallpaper), Ikon (bentuk & warna), Suara (nada notifikasi), Perangkat (nama), Baterai.
 * Perubahan tampilan fisik dikirim ke server -> diterapkan ke model 3D item (custom_model_data).
 */
public class SettingsApp implements PhoneApp {
    private static final String[] COLOR_NAMES = {"Body", "Frame", "Buttons", "Camera", "Screen", "Accent", "Case"};
    private static final String[] MATERIAL_NAMES = {"Matte", "Glossy", "Metallic", "Glass", "Gradient", "Carbon"};
    private static final String[] FRAME_NAMES = {"Round", "Flat", "Bold"};
    private static final String[] CAMERA_NAMES = {"Single", "Dual", "Triple"};
    private static final String[] ACCENT_NAMES = {"None", "Stripe", "Dots", "Stars", "Logo"};
    private static final String[] CASE_NAMES = {"None", "Bumper", "Clear"};

    private String page = "main";
    private int tab;
    private int colorTarget;
    private boolean dirtyLook;
    private int sendTimer;
    private String nameDraft;
    private final List<Object[]> labels = new ArrayList<>();

    // ------------------------------------------------------------------ helpers
    private static int getColor(PhoneLook l, int i) {
        return switch (i) {
            case 0 -> l.bodyColor;
            case 1 -> l.frameColor;
            case 2 -> l.buttonColor;
            case 3 -> l.cameraColor;
            case 4 -> l.screenColor;
            case 5 -> l.accentColor;
            default -> l.caseColor;
        };
    }

    private static void setColor(PhoneLook l, int i, int v) {
        v &= 0xFFFFFF;
        switch (i) {
            case 0 -> l.bodyColor = v;
            case 1 -> l.frameColor = v;
            case 2 -> l.buttonColor = v;
            case 3 -> l.cameraColor = v;
            case 4 -> l.screenColor = v;
            case 5 -> l.accentColor = v;
            default -> l.caseColor = v;
        }
    }

    private void sendLook(PhoneContext c) {
        dirtyLook = false;
        c.send("set_look", Json.obj(Json.GSON.toJson(c.profile().look)));
    }

    private void touchLook() {
        dirtyLook = true;
        sendTimer = 0;
    }

    private void saveSettings(PhoneContext c) {
        c.send("set_settings", Json.obj(Json.GSON.toJson(c.profile().settings)));
    }

    private void go(PhoneContext c, String p) {
        if (dirtyLook) sendLook(c);
        page = p;
        tab = 0;
        labels.clear();
        c.rebuild();
    }

    private void label(int x, int y, String s) {
        labels.add(new Object[]{x, y, s});
    }

    // ------------------------------------------------------------------ build
    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        labels.clear();
        switch (page) {
            case "customize" -> initCustomize(c, t);
            case "display" -> initDisplay(c, t);
            case "sound" -> initSound(c, t);
            case "device" -> initDevice(c, t);
            case "language" -> initLanguage(c, t);
            case "security" -> initSecurity(c, t);
            case "account" -> initAccount(c, t);
            case "battery", "about" -> { }
            default -> initMain(c, t);
        }
    }

    private void initMain(PhoneContext c, Theme t) {
        String[][] items = {{"customize", Lang.t("Appearance"), Lang.t("Colors, material, camera, frame")}, {"display", Lang.t("Display"), Lang.t("Theme & wallpaper")},
                {"sound", Lang.t("Sound"), Lang.t("Notification tone")},
                {"device", Lang.t("Device"), Lang.t("Name & number")}, {"language", Lang.t("Language & region"), Lang.t("Language, region, currency")},
                {"security", Lang.t("Security"), Lang.t("Screen lock")}, {"account", Lang.t("MySmapho account"), Lang.t("Backup & restore")},
                {"battery", Lang.t("Battery"), Lang.t("Status & charging")}, {"about", Lang.t("About"), "MySmapho"}};
        int visible = (c.h - 24) / 25;
        mainScroll = Math.max(0, Math.min(mainScroll, items.length - visible));
        for (int i = 0; i < visible && mainScroll + i < items.length; i++) {
            final String id = items[mainScroll + i][0];
            c.add(Ui.row(t, c.x + 4, c.y + 3 + i * 25, c.w - 8, 23, items[mainScroll + i][1], items[mainScroll + i][2], () -> go(c, id)));
        }
        c.add(Ui.chip(t, c.x + 4, c.y + c.h - 18, 20, 14, "^", false, () -> {
            mainScroll = Math.max(0, mainScroll - 2);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, c.y + c.h - 18, 20, 14, "v", false, () -> {
            mainScroll += 2;
            c.rebuild();
        }));
    }

    private void initCustomize(PhoneContext c, Theme t) {
        PhoneLook l = c.profile().look;
        int ty = c.y + 58;
        String[] tabs = {Lang.t("Color"), Lang.t("Material"), Lang.t("Details")};
        int tw = (c.w - 8) / 3;
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            c.add(Ui.chip(t, c.x + 4 + i * tw, ty, tw - 2, 14, tabs[i], tab == i, () -> {
                tab = idx;
                c.rebuild();
            }));
        }
        int y = ty + 18;
        int w = c.w - 8, x = c.x + 4;
        if (tab == 0) {
            int cw = w / 4;
            for (int i = 0; i < COLOR_NAMES.length; i++) {
                final int idx = i;
                c.add(Ui.chip(t, x + (i % 4) * cw, y + (i / 4) * 14, cw - 2, 12, Lang.t(COLOR_NAMES[i]), colorTarget == i, () -> {
                    colorTarget = idx;
                    c.rebuild();
                }));
            }
            y += 30;
            ColorPicker.build(t, x, y, w, getColor(l, colorTarget), c::add, rgb -> {
                setColor(l, colorTarget, rgb);
                touchLook();
            }, () -> {
                touchLook();
                c.rebuild();
            });
        } else if (tab == 1) {
            label(x, y, Lang.t("Material"));
            y += 10;
            int cw = w / 3;
            for (int i = 0; i < 6; i++) {
                final String m = PhoneLook.MATERIALS.get(i);
                c.add(Ui.chip(t, x + (i % 3) * cw, y + (i / 3) * 16, cw - 2, 14, Lang.t(MATERIAL_NAMES[i]), l.material.equals(m), () -> {
                    l.material = m;
                    touchLook();
                    c.rebuild();
                }));
            }
            y += 38;
            label(x, y, Lang.t("Look presets"));
            y += 10;
            for (int i = 0; i < 6; i++) {
                final int idx = i;
                c.add(Ui.chip(t, x + (i % 3) * cw, y + (i / 3) * 16, cw - 2, 14, Lang.t(PhoneLook.PRESET_NAMES[i]), false, () -> {
                    c.profile().look = PhoneLook.preset(idx);
                    sendLook(c);
                    c.rebuild();
                }));
            }
        } else {
            y = chips(c, t, x, y, w, Lang.t("Frame shape"), FRAME_NAMES, PhoneLook.FRAMES, l.frameShape, v -> l.frameShape = v);
            y = chips(c, t, x, y, w, Lang.t("Camera design"), CAMERA_NAMES, PhoneLook.CAMERAS, l.cameraDesign, v -> l.cameraDesign = v);
            y = chips(c, t, x, y, w, Lang.t("Decorative accent"), ACCENT_NAMES, PhoneLook.ACCENTS, l.accent, v -> l.accent = v);
            chips(c, t, x, y, w, Lang.t("Case"), CASE_NAMES, PhoneLook.CASES, l.caseStyle, v -> l.caseStyle = v);
        }
    }

    private int chips(PhoneContext c, Theme t, int x, int y, int w, String title, String[] names, List<String> values, String cur,
                      java.util.function.Consumer<String> set) {
        label(x, y, Lang.t(title));
        y += 10;
        int perRow = 3, cw = w / perRow;
        for (int i = 0; i < names.length; i++) {
            final String v = values.get(i);
            c.add(Ui.chip(t, x + (i % perRow) * cw, y + (i / perRow) * 15, cw - 2, 13, Lang.t(names[i]), cur.equals(v), () -> {
                set.accept(v);
                touchLook();
                c.rebuild();
            }));
        }
        return y + ((names.length + perRow - 1) / perRow) * 15 + 4;
    }

    private void initDisplay(PhoneContext c, Theme t) {
        PhoneSettings st = c.profile().settings;
        int x = c.x + 4, w = c.w - 8, y = c.y + 14;
        label(x, c.y + 3, Lang.t("Theme"));
        int hw = w / 2;
        c.add(Ui.chip(t, x, y, hw - 2, 14, Lang.t("Light"), !st.darkTheme, () -> {
            st.darkTheme = false;
            saveSettings(c);
            c.rebuild();
        }));
        c.add(Ui.chip(t, x + hw, y, hw - 2, 14, Lang.t("Dark"), st.darkTheme, () -> {
            st.darkTheme = true;
            saveSettings(c);
            c.rebuild();
        }));
        y += 24;
        label(x, y, "Wallpaper");
        y += 10;
        int sw = w / 4;
        for (int i = 0; i < PhoneSettings.WALLPAPERS.length; i++) {
            final int idx = i;
            final int[] cols = PhoneSettings.WALLPAPERS[i];
            c.add(Ui.hit(x + (i % 4) * sw, y + (i / 4) * 24, sw - 3, 21, () -> {
                st.wallpaper = idx;
                st.wallpaperPhoto = "";
                saveSettings(c);
                c.rebuild();
            }, (b, g, hov) -> {
                g.fillGradient(b.getX(), b.getY(), b.getX() + b.getWidth(), b.getY() + b.getHeight(), Draw.argb(cols[0]), Draw.argb(cols[1]));
                if (st.wallpaperPhoto.isEmpty() && st.wallpaper == idx) g.outline(b.getX(), b.getY(), b.getWidth(), b.getHeight(), 0xFFFFFFFF);
            }));
        }
        y += 52;
        label(x, y, Lang.t("Photo (from Camera/Gallery)"));
        y += 10;
        List<Path> photos = PhotoTextures.list(true);
        for (int i = 0; i < Math.min(4, photos.size()); i++) {
            final Path p = photos.get(i);
            c.add(Ui.hit(x + i * sw, y, sw - 3, 24, () -> {
                st.wallpaperPhoto = p.getFileName().toString();
                saveSettings(c);
                c.rebuild();
            }, (b, g, hov) -> {
                Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 2, t.surface2);
                var tex = PhotoTextures.get(p, 128);
                if (tex != null) Draw.photo(g, tex.id(), tex.w(), tex.h(), b.getX(), b.getY(), b.getWidth(), b.getHeight(), true);
                if (st.wallpaperPhoto.equals(p.getFileName().toString())) g.outline(b.getX(), b.getY(), b.getWidth(), b.getHeight(), 0xFFFFFFFF);
            }));
        }
        if (photos.isEmpty()) label(x, y + 4, Lang.t("No photos yet"));
    }

    private void initSound(PhoneContext c, Theme t) {
        PhoneSettings st = c.profile().settings;
        for (int i = 0; i < PhoneSettings.TONES.size(); i++) {
            final String tone = PhoneSettings.TONES.get(i);
            c.add(Ui.chip(t, c.x + 4, c.y + 4 + i * 19, c.w - 8, 17, Lang.t(PhoneSettings.TONE_NAMES[i]), st.tone.equals(tone), () -> {
                st.tone = tone;
                SoundCompat.tone(tone, 1.0f);
                saveSettings(c);
                c.rebuild();
            }));
        }
        c.add(Ui.chip(t, c.x + 4, c.y + 4 + 6 * 19 + 4, c.w - 8, 17, st.silent ? Lang.t("Silent: ON") : Lang.t("Silent: off"), st.silent, () -> {
            st.silent = !st.silent;
            saveSettings(c);
            c.rebuild();
        }));
    }

    private int mainScroll;
    private int regionScroll;
    private String lockSet;
    private int lockStep;
    private String lockFirst;
    private SecretInput secretInput;
    private String aUser = "", aPass = "";
    private boolean confirmReset;

    private void chooseLock(PhoneContext c, String type) {
        PhoneSettings st = c.profile().settings;
        if (type.equals("swipe")) {
            LockUtil.setLock(st, "swipe", "");
            saveSettings(c);
            c.rebuild();
            return;
        }
        lockSet = type;
        lockStep = 0;
        lockFirst = null;
        secretInput = new SecretInput(type, secret -> onSecret(c, secret));
        c.rebuild();
    }

    private void onSecret(PhoneContext c, String secret) {
        PhoneSettings st = c.profile().settings;
        if (lockStep == 0) {
            lockFirst = secret;
            lockStep = 1;
            secretInput.reset();
        } else if (secret.equals(lockFirst)) {
            LockUtil.setLock(st, lockSet, secret);
            saveSettings(c);
            lockSet = null;
            ClientState.toast(Lang.t("Phone"), Lang.t("Lock saved"));
        } else {
            ClientState.toast(Lang.t("Phone"), Lang.t("Codes do not match"));
            lockStep = 0;
            lockFirst = null;
            secretInput.reset();
        }
        c.rebuild();
    }

    private void initSecurity(PhoneContext c, Theme t) {
        PhoneSettings st = c.profile().settings;
        int x = c.x + 4, w = c.w - 8;
        if (lockSet == null) {
            String[] types = {"swipe", "pattern", "pin", "password"};
            String[] names = {"Swipe", "Pattern", "PIN", "Password"};
            label(x, c.y + 3, Lang.t("Screen lock"));
            for (int i = 0; i < 4; i++) {
                final String type = types[i];
                c.add(Ui.chip(t, x, c.y + 14 + i * 20, w, 18, Lang.t(names[i]), st.lockType.equals(type), () -> chooseLock(c, type)));
            }
        } else {
            secretInput.init(c, x + 2, c.y + 30, w - 4);
            c.add(Ui.button(t, x, c.y + c.h - 20, w, 16, Lang.t("Cancel"), () -> {
                lockSet = null;
                c.rebuild();
            }));
        }
    }

    private void initAccount(PhoneContext c, Theme t) {
        int x = c.x + 4, w = c.w - 8, y = c.y + 4;
        if (c.profile().account.isEmpty()) {
            EditBox u = new EditBox(c.font(), x, y + 30, w, 16, Component.literal("Username"));
            u.setMaxLength(16);
            u.setHint(Component.literal(Lang.t("Username")));
            u.setValue(aUser);
            u.setResponder(s -> aUser = s);
            c.add(u);
            EditBox p = new EditBox(c.font(), x, y + 50, w, 16, Component.literal("Password"));
            p.setMaxLength(32);
            p.setHint(Component.literal(Lang.t("Password")));
            p.setValue(aPass);
            p.setResponder(s -> aPass = s);
            c.add(p);
            c.add(Ui.accent(t, x, y + 72, w, 18, Lang.t("Sign in"), t.accent, () -> sendCredentials(c, "acct_login")));
            c.add(Ui.accent(t, x, y + 94, w, 18, Lang.t("Create account"), 0xFF16A34A, () -> sendCredentials(c, "acct_create")));
        } else {
            c.add(Ui.button(t, x, y + 34, w, 18, Lang.t("Back up now"), () -> c.send("acct_backup")));
            c.add(Ui.button(t, x, y + 56, w, 18, Lang.t("Sign out"), () -> c.send("acct_logout")));
            c.add(Ui.accent(t, x, y + 86, w, 18, Lang.t(confirmReset ? "Tap again to erase this phone" : "Factory reset"), 0xFFDC2626, () -> {
                if (!confirmReset) {
                    confirmReset = true;
                    c.rebuild();
                } else {
                    confirmReset = false;
                    c.send("factory_reset");
                }
            }));
        }
    }

    private void sendCredentials(PhoneContext c, String action) {
        JsonObject o = new JsonObject();
        o.addProperty("user", aUser.trim());
        o.addProperty("pass", aPass);
        c.send(action, o);
    }

    private void initLanguage(PhoneContext c, Theme t) {
        PhoneSettings st = c.profile().settings;
        int x = c.x + 4, w = c.w - 8, y = c.y + 14;
        label(x, c.y + 3, Lang.t("Language"));
        for (int i = 0; i < Lang.AVAILABLE.size(); i++) {
            final String code = Lang.AVAILABLE.get(i)[0];
            c.add(Ui.chip(t, x, y + i * 17, w, 15, Lang.AVAILABLE.get(i)[1], st.language.equals(code), () -> {
                st.language = code;
                Lang.set(code);
                saveSettings(c);
                c.rebuild();
            }));
        }
        y += Lang.AVAILABLE.size() * 17 + 14;
        label(x, y - 11, Lang.t("Region (sets your currency)"));
        int rh = 17, visible = Math.max(2, (c.y + c.h - 22 - y) / rh);
        regionScroll = Math.max(0, Math.min(regionScroll, Regions.ALL.size() - visible));
        for (int i = 0; i < visible && regionScroll + i < Regions.ALL.size(); i++) {
            Regions.Region r = Regions.ALL.get(regionScroll + i);
            c.add(Ui.chip(t, x, y + i * rh, w - 22, rh - 2, r.name() + " (" + r.currency() + ")", st.region.equals(r.id()), () -> {
                st.region = r.id();
                saveSettings(c);
                c.rebuild();
            }));
        }
        c.add(Ui.chip(t, x + w - 20, y, 20, 15, "^", false, () -> {
            regionScroll = Math.max(0, regionScroll - 3);
            c.rebuild();
        }));
        c.add(Ui.chip(t, x + w - 20, y + 17, 20, 15, "v", false, () -> {
            regionScroll += 3;
            c.rebuild();
        }));
    }

    private void initDevice(PhoneContext c, Theme t) {
        PhoneSettings st = c.profile().settings;
        if (nameDraft == null) nameDraft = st.deviceName;
        label(c.x + 4, c.y + 4, Lang.t("Device name"));
        EditBox box = new EditBox(c.font(), c.x + 4, c.y + 16, c.w - 8, 16, Component.literal(Lang.t("Name")));
        box.setMaxLength(20);
        box.setValue(nameDraft);
        box.setResponder(s -> nameDraft = s);
        c.add(box);
        c.add(Ui.accent(t, c.x + 4, c.y + 36, c.w - 8, 16, Lang.t("Save name"), t.accent, () -> {
            st.deviceName = nameDraft;
            st.sanitize();
            nameDraft = st.deviceName;
            saveSettings(c);
            ClientState.toast(Lang.t("Device"), Lang.t("Name: ") + st.deviceName);
            c.rebuild();
        }));
        label(c.x + 4, c.y + 62, Lang.t("Phone number: ") + c.profile().number);
        label(c.x + 4, c.y + 74, Lang.t("Owner: ") + c.profile().name);
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        for (Object[] l : labels) Draw.text(g, f, (String) l[2], (Integer) l[0], (Integer) l[1], t.dim);
        if (page.equals("security") && lockSet != null) {
            String[] titles = {"Draw a new pattern", "Draw it again to confirm"};
            String[] pinT = {"Enter a new PIN (4-6 digits)", "Enter the PIN again"};
            String[] pwT = {"Type a new password (4+ characters)", "Type it again"};
            String[] set = lockSet.equals("pattern") ? titles : (lockSet.equals("pin") ? pinT : pwT);
            int yy = c.y + 4;
            for (String s : Draw.wrap(f, Lang.t(set[lockStep]), c.w - 8)) {
                Draw.text(g, f, s, c.x + 4, yy, t.text);
                yy += 10;
            }
            if (secretInput != null) secretInput.render(c, g);
        } else if (page.equals("account")) {
            if (c.profile().account.isEmpty()) {
                int yy = c.y + 4;
                for (String s : Draw.wrap(f, Lang.t("Sign in or create an account to back up and restore this phone."), c.w - 8)) {
                    Draw.text(g, f, s, c.x + 4, yy, t.dim);
                    yy += 9;
                }
            } else {
                Draw.text(g, f, Lang.t("Signed in as ") + c.profile().account, c.x + 4, c.y + 6, 0xFF22C55E);
                Draw.text(g, f, Lang.t("Auto-backup is on."), c.x + 4, c.y + 18, t.dim);
            }
        }
        if (page.equals("customize")) {
            PhonePreview.draw(g, c.x + (c.w - 26) / 2, c.y + 4, 26, 50, c.profile().look);
        } else if (page.equals("battery")) {
            var r = com.smartphonemod.client.DeviceBattery.get();
            float b = r.pct();
            int bw = c.w - 16;
            Draw.rrect(g, c.x + 8, c.y + 12, bw, 22, 6, t.surface2);
            int col = b < 15 ? 0xFFEF4444 : (b < 30 ? 0xFFF59E0B : 0xFF22C55E);
            Draw.rrect(g, c.x + 10, c.y + 14, Math.max(2, (int) ((bw - 4) * b / 100f)), 18, 4, col);
            Draw.ctext(g, f, com.smartphonemod.client.DeviceBattery.label(), c.x + c.w / 2, c.y + 19, 0xFFFFFFFF);
            int y = c.y + 44;
            for (String s : Draw.wrap(f, Lang.t(r.charging() ? "Charging" : "This is your device's real battery."), c.w - 12)) {
                Draw.text(g, f, s, c.x + 6, y, t.text);
                y += 10;
            }
        } else if (page.equals("about")) {
            int y = c.y + 8;
            for (String s : Draw.wrap(f, "MySmapho 0.6.0\nMinecraft Java 26.2 - Fabric\n" + Lang.t("Each player's data is stored in the world: smartphone_mod/players/<uuid>.json"), c.w - 12)) {
                Draw.text(g, f, s, c.x + 6, y, t.text);
                y += 10;
            }
        }
    }

    @Override
    public void tick(PhoneContext c) {
        if (dirtyLook && ++sendTimer >= 10) {
            sendLook(c);
        }
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (!page.equals("main")) {
            go(c, "main");
            return true;
        }
        return false;
    }

    @Override
    public void onClose(PhoneContext c) {
        if (dirtyLook) sendLook(c);
    }

    @Override
    public void onData(PhoneContext c) {
        if (!dirtyLook) c.rebuild();
    }
}

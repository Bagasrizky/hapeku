package com.smartphonemod.client.app;

import com.google.gson.JsonObject;
import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.ColorPicker;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.PhonePreview;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneLook;
import com.smartphonemod.data.PhoneSettings;
import com.smartphonemod.data.Regions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Pengaturan awal perangkat baru: bahasa, masuk akun MySmapho (pulihkan data) atau mulai baru,
 * nama, warna, region, buat akun (opsional), selesai.
 */
public class SetupApp implements PhoneApp {
    private static final int STEPS = 7;
    private int step;
    private int scroll;
    private boolean signingIn;
    private String name;
    private String user = "", pass = "";

    private EditBox box(PhoneContext c, int x, int y, int w, String hint, String value, java.util.function.Consumer<String> set, int max) {
        EditBox b = new EditBox(c.font(), x, y, w, 16, Component.literal(hint));
        b.setMaxLength(max);
        b.setHint(Component.literal(Lang.t(hint)));
        b.setValue(value);
        b.setResponder(set);
        c.add(b);
        return b;
    }

    private void sendDraft(PhoneContext c) {
        c.send("set_look", Json.obj(Json.GSON.toJson(c.profile().look)));
        c.send("set_settings", Json.obj(Json.GSON.toJson(c.profile().settings)));
    }

    private void credentials(PhoneContext c, int x, int y, int w) {
        EditBox u = box(c, x, y, w, "Username", user, s -> user = s, 16);
        box(c, x, y + 20, w, "Password", pass, s -> pass = s, 32);
        c.screen.setFocused(u);
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        PhoneSettings st = c.profile().settings;
        PhoneLook look = c.profile().look;
        if (name == null) name = st.deviceName.equals("Smartphone") ? "My Smapho" : st.deviceName;
        int x = c.x + 6, w = c.w - 12, y = c.y + 34;
        switch (step) {
            case 0 -> {
                for (int i = 0; i < Lang.AVAILABLE.size(); i++) {
                    final String code = Lang.AVAILABLE.get(i)[0];
                    c.add(Ui.chip(t, x, y + i * 20, w, 18, Lang.AVAILABLE.get(i)[1], st.language.equals(code), () -> {
                        st.language = code;
                        Lang.set(code);
                        c.rebuild();
                    }));
                }
            }
            case 1 -> {
                if (signingIn) {
                    credentials(c, x, y + 8, w);
                    c.add(Ui.accent(t, x, y + 54, w, 18, Lang.t("Sign in"), t.accent, () -> {
                        JsonObject o = new JsonObject();
                        o.addProperty("user", user.trim());
                        o.addProperty("pass", pass);
                        c.send("acct_login", o);
                    }));
                    c.add(Ui.button(t, x, y + 76, w, 18, Lang.t("Back"), () -> {
                        signingIn = false;
                        c.rebuild();
                    }));
                } else {
                    c.add(Ui.accent(t, x, y + 30, w, 20, Lang.t("Sign in"), t.accent, () -> {
                        signingIn = true;
                        c.rebuild();
                    }));
                }
            }
            case 2 -> {
                EditBox b = box(c, x, y + 12, w, "Name", name, s -> name = s, 20);
                c.screen.setFocused(b);
            }
            case 3 -> ColorPicker.build(t, x, y + 64, w, look.bodyColor, c::add, rgb -> look.bodyColor = rgb & 0xFFFFFF, () -> c.rebuild());
            case 4 -> {
                int rh = 19, visible = (c.h - 34 - 26) / rh;
                scroll = Math.max(0, Math.min(scroll, Regions.ALL.size() - visible));
                for (int i = 0; i < visible && scroll + i < Regions.ALL.size(); i++) {
                    Regions.Region r = Regions.ALL.get(scroll + i);
                    c.add(Ui.chip(t, x, y + i * rh, w - 22, rh - 2, r.name() + " (" + r.currency() + ")", st.region.equals(r.id()), () -> {
                        st.region = r.id();
                        c.rebuild();
                    }));
                }
                c.add(Ui.chip(t, x + w - 20, y, 20, 18, "^", false, () -> {
                    scroll = Math.max(0, scroll - 3);
                    c.rebuild();
                }));
                c.add(Ui.chip(t, x + w - 20, y + 20, 20, 18, "v", false, () -> {
                    scroll += 3;
                    c.rebuild();
                }));
            }
            case 5 -> {
                if (c.profile().account.isEmpty()) {
                    credentials(c, x, y + 8, w);
                    c.add(Ui.accent(t, x, y + 54, w, 18, Lang.t("Create account"), 0xFF16A34A, () -> {
                        sendDraft(c);
                        JsonObject o = new JsonObject();
                        o.addProperty("user", user.trim());
                        o.addProperty("pass", pass);
                        c.send("acct_create", o);
                    }));
                }
            }
            default -> { }
        }
        int by = c.y + c.h - 22;
        if (step > 0 && !(step == 1 && signingIn)) c.add(Ui.button(t, c.x + 4, by, 50, 18, Lang.t("Back"), () -> {
            step--;
            c.rebuild();
        }));
        boolean last = step == STEPS - 1;
        if (!(step == 1 && signingIn)) {
            String label = last ? "Start" : (step == 5 && c.profile().account.isEmpty() ? "Skip" : (step == 1 ? "Set up as new" : "Next"));
            c.add(Ui.accent(t, c.x + c.w - 84, by, 80, 18, Lang.t(label), last ? 0xFF16A34A : t.accent, () -> {
                if (step == 2) {
                    st.deviceName = name;
                    st.sanitize();
                    name = st.deviceName;
                }
                if (last) finish(c);
                else {
                    step++;
                    c.rebuild();
                }
            }));
        }
    }

    private void finish(PhoneContext c) {
        PhoneSettings st = c.profile().settings;
        st.setupDone = true;
        st.sanitize();
        sendDraft(c);
        c.send("bank_sync");
        c.screen.unlock();
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        PhoneSettings st = c.profile().settings;
        String[] titles = {"Welcome! Choose your language", "MySmapho account", "Name your device", "Pick a color", "Where are you?", "Back up with an account", "All set!"};
        int cx = c.x + c.w / 2;
        for (int i = 0; i < STEPS; i++) g.fill(cx - 35 + i * 10, c.y + 6, cx - 35 + i * 10 + 6, c.y + 9, i <= step ? t.accent : t.surface2);
        int y = c.y + 14;
        for (String s : Draw.wrap(f, Lang.t(titles[step]), c.w - 12)) {
            Draw.ctext(g, f, s, cx, y, t.text);
            y += 10;
        }
        switch (step) {
            case 1 -> {
                String[] lines = signingIn
                        ? new String[]{Lang.t("Restore your data on this new phone.")}
                        : new String[]{Lang.t("Have an account? Sign in to bring back"), Lang.t("your contacts, messages and settings.")};
                for (int i = 0; i < lines.length; i++) Draw.ctext(g, f, Draw.fit(f, lines[i], c.w - 8), cx, c.y + (signingIn ? 26 : 70) + i * 10, t.dim);
            }
            case 2 -> Draw.text(g, f, Lang.t("You can change this later in Settings."), c.x + 6, c.y + 68, t.dim);
            case 3 -> PhonePreview.draw(g, cx - 14, c.y + 32, 28, 52, c.profile().look);
            case 5 -> {
                if (!c.profile().account.isEmpty()) Draw.ctext(g, f, Lang.t("Signed in as ") + c.profile().account, cx, c.y + 60, 0xFF22C55E);
                else Draw.ctext(g, f, Lang.t("Optional: restore this phone anytime."), cx, c.y + 30, t.dim);
            }
            case 6 -> {
                Regions.Region r = Regions.find(st.region);
                String[] lines = {Lang.t("Name: ") + st.deviceName, Lang.t("Region: ") + r.name(), Lang.t("Currency: ") + r.currency(),
                        Lang.t("Language: ") + Lang.AVAILABLE.stream().filter(l -> l[0].equals(st.language)).findFirst().orElse(Lang.AVAILABLE.get(0))[1]};
                for (int i = 0; i < lines.length; i++) Draw.text(g, f, Draw.fit(f, lines[i], c.w - 12), c.x + 8, c.y + 40 + i * 12, t.text);
                Draw.text(g, f, Lang.t("A bank account is created for you."), c.x + 8, c.y + 96, t.dim);
            }
            default -> { }
        }
    }
}

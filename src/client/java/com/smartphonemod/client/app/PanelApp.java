package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.NotificationHud;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.AppIcons;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.Apps;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Panel notifikasi (tab 0) dan Quick panel (tab 1). Dibuka dengan mengetuk status bar. */
public class PanelApp implements PhoneApp {
    public static int tab;
    private int scroll;

    private static void save(PhoneContext c) {
        c.send("set_settings", Json.obj(Json.GSON.toJson(c.profile().settings)));
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        int tw = c.w / 2;
        c.add(Ui.chip(t, c.x + 3, c.y + 2, tw - 4, 14, Lang.t("Notifications"), tab == 0, () -> {
            tab = 0;
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + tw + 1, c.y + 2, tw - 4, 14, Lang.t("Quick panel"), tab == 1, () -> {
            tab = 1;
            c.rebuild();
        }));
        if (tab == 0) initNotifications(c, t);
        else initQuick(c, t);
    }

    private void initNotifications(PhoneContext c, Theme t) {
        List<NotificationHud.Note> list = new ArrayList<>(NotificationHud.HISTORY);
        java.util.Collections.reverse(list);
        int rh = 30, top = c.y + 20, visible = (c.h - 20 - 22) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, list.size() - visible)));
        PhoneSettings st = c.profile().settings;
        for (int i = 0; i < visible && scroll + i < list.size(); i++) {
            NotificationHud.Note n = list.get(scroll + i);
            c.add(Ui.hit(c.x + 4, top + i * rh, c.w - 8, rh - 2, () -> {
                if (Apps.IDS.contains(n.app)) c.screen.openApp(n.app, null);
            }, (b, g, hov) -> {
                var f = c.font();
                Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 5, hov ? Draw.mix(t.surface, t.text, 0.1f) : t.surface);
                AppIcons.draw(g, n.app.equals("system") ? "settings" : n.app, b.getX() + 4, b.getY() + 5, 18, st);
                Draw.text(g, f, Draw.fit(f, n.title, b.getWidth() - 62), b.getX() + 26, b.getY() + 4, t.text);
                String line2 = n.count > 1 ? n.count + " " + Lang.t(n.app.equals("messages") ? "new messages" : "new notifications") : n.text;
                Draw.text(g, f, Draw.fit(f, line2, b.getWidth() - 30), b.getX() + 26, b.getY() + 15, t.dim);
                Draw.rtext(g, f, Fmt.dateTime(n.time).substring(6), b.getX() + b.getWidth() - 4, b.getY() + 4, t.dim);
            }));
        }
        int by = c.y + c.h - 20;
        c.add(Ui.chip(t, c.x + 4, by, 20, 16, "^", false, () -> {
            scroll = Math.max(0, scroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 16, "v", false, () -> {
            scroll++;
            c.rebuild();
        }));
        c.add(Ui.button(t, c.x + 50, by, c.w - 54, 16, Lang.t("Clear all"), () -> {
            NotificationHud.HISTORY.clear();
            c.rebuild();
        }));
    }

    private interface Toggle {
        boolean get(PhoneSettings s);

        void set(PhoneSettings s, boolean v);
    }

    private void tile(PhoneContext c, Theme t, int x, int y, int w, int h, String label, Toggle tg) {
        PhoneSettings st = c.profile().settings;
        boolean on = tg.get(st);
        c.add(Ui.hit(x, y, w, h, () -> {
            tg.set(st, !tg.get(st));
            save(c);
            c.rebuild();
        }, (b, g, hov) -> {
            var f = c.font();
            Draw.rrect(g, b.getX(), b.getY(), w, h, 6, on ? t.accent : (hov ? Draw.mix(t.surface2, t.text, 0.1f) : t.surface2));
            int fg = on ? 0xFFFFFFFF : t.text;
            Draw.text(g, f, Draw.fit(f, label, w - 8), b.getX() + 5, b.getY() + 5, fg);
            Draw.text(g, f, Lang.t(on ? "On" : "Off"), b.getX() + 5, b.getY() + 15, on ? 0xFFDBEAFE : t.dim);
        }));
    }

    private void initQuick(PhoneContext c, Theme t) {
        int w = (c.w - 12) / 2, h = 24, x = c.x + 4, y = c.y + 20;
        tile(c, t, x, y, w, h, Lang.t("Flashlight"), new Toggle() {
            public boolean get(PhoneSettings s) { return s.flashlight; }
            public void set(PhoneSettings s, boolean v) { s.flashlight = v; }
        });
        tile(c, t, x + w + 4, y, w, h, Lang.t("Silent"), new Toggle() {
            public boolean get(PhoneSettings s) { return s.silent; }
            public void set(PhoneSettings s, boolean v) { s.silent = v; }
        });
        tile(c, t, x, y + h + 4, w, h, Lang.t("Dark mode"), new Toggle() {
            public boolean get(PhoneSettings s) { return s.darkTheme; }
            public void set(PhoneSettings s, boolean v) { s.darkTheme = v; }
        });
        tile(c, t, x + w + 4, y + h + 4, w, h, Lang.t("Do not disturb"), new Toggle() {
            public boolean get(PhoneSettings s) { return s.dnd; }
            public void set(PhoneSettings s, boolean v) { s.dnd = v; }
        });
        tile(c, t, x, y + 2 * (h + 4), w, h, Lang.t("Airplane mode"), new Toggle() {
            public boolean get(PhoneSettings s) { return s.airplane; }
            public void set(PhoneSettings s, boolean v) { s.airplane = v; }
        });
        tile(c, t, x, y + 3 * (h + 4), w, h, Lang.t("Hand display"), new Toggle() {
            public boolean get(PhoneSettings s) { return s.heldScreen; }
            public void set(PhoneSettings s, boolean v) { s.heldScreen = v; }
        });
        String[] apps = {"camera", "calculator", "bank", "settings"};
        int iy = y + 4 * (h + 4) + 4, cw = c.w / apps.length;
        PhoneSettings st = c.profile().settings;
        for (int i = 0; i < apps.length; i++) {
            final String id = apps[i];
            c.add(Ui.hit(c.x + i * cw, iy, cw, 34, () -> c.screen.openApp(id, null), (b, g, hov) -> {
                if (hov) Draw.rrect(g, b.getX() + 2, b.getY(), b.getWidth() - 4, 34, 6, 0x33FFFFFF);
                AppIcons.draw(g, id, b.getX() + (b.getWidth() - 20) / 2, b.getY() + 2, 20, st);
                String n = Lang.t(AppIcons.NAMES.get(id));
                Draw.ctext(g, c.font(), Draw.fit(c.font(), n, b.getWidth() - 2), b.getX() + b.getWidth() / 2, b.getY() + 24, c.theme().text);
            }));
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        if (tab == 0 && NotificationHud.HISTORY.isEmpty()) Draw.ctext(g, c.font(), Lang.t("No notifications"), c.x + c.w / 2, c.y + 60, t.dim);
        if (tab == 1) {
            Draw.text(g, c.font(), Lang.t("Battery") + " " + com.smartphonemod.client.DeviceBattery.label(), c.x + 6, c.y + c.h - 12, t.dim);
        }
    }

    @Override
    public boolean onBack(PhoneContext c) {
        c.screen.openApp(c.screen.returnApp(), null);
        return true;
    }

    @Override
    public void onData(PhoneContext c) {
        c.rebuild();
    }
}

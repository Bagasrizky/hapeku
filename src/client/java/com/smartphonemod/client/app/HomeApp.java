package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.AppIcons;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.Apps;
import com.smartphonemod.data.PhoneSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Home screen: jam, ikon aplikasi (2 halaman), mode atur susunan (pilih lalu tukar posisi). */
public class HomeApp implements PhoneApp {
    
    private static final int COLS = 4, ROWS = 4, CLOCK_H = 40;
    private static int page;
    private boolean edit;
    private int selected = -1;

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        PhoneSettings st = c.profile().settings;
        List<String> layout = c.profile().layout;
        int gx = c.x, gy = c.y + CLOCK_H, gw = c.w, gh = c.h - CLOCK_H - 16;
        int cw = gw / COLS, ch = gh / ROWS;
        int icon = Math.max(14, Math.min(24, Math.min(cw - 8, ch - 15)));
        for (int i = 0; i < Apps.SLOTS_PER_PAGE; i++) {
            final int slot = page * Apps.SLOTS_PER_PAGE + i;
            final String id = layout.get(slot);
            int cx = gx + (i % COLS) * cw, cy = gy + (i / COLS) * ch;
            final int ix = cx + (cw - icon) / 2, iy = cy + 2;
            final int size = icon;
            c.add(Ui.hit(cx, cy, cw, ch, () -> tap(c, slot, id, new int[]{ix, iy, size, size}), (b, g, hov) -> {
                var f = c.font();
                boolean sel = slot == selected;
                if (id.isEmpty()) {
                    if (edit) g.outline(ix, iy, size, size, 0x66FFFFFF);
                    return;
                }
                if (sel || (hov && edit)) Draw.rrect(g, ix - 3, iy - 3, size + 6, size + 6, 8, 0x55FFFFFF);
                AppIcons.draw(g, id, ix, iy, size, st);
                String name = Draw.fit(f, Lang.t(AppIcons.NAMES.get(id)), cw - 1);
                Draw.shadow(g, f, name, cx + (cw - Draw.width(f, name)) / 2, iy + size + 3, 0xFFFFFFFF);
                int badge = id.equals("messages") ? c.profile().unreadMessages() : (id.equals("phone") ? c.profile().missedCalls() : 0);
                if (badge > 0) {
                    Draw.rrect(g, ix + size - 6, iy - 3, 10, 10, 5, 0xFFEF4444);
                    Draw.ctext(g, f, badge > 9 ? "+" : String.valueOf(badge), ix + size - 1, iy - 1, 0xFFFFFFFF);
                }
            }));
        }
        int by = gy + gh + 2;
        c.add(Ui.chip(t, c.x + 4, by, 22, 12, "<", false, () -> {
            page = Math.max(0, page - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 28, by, 22, 12, ">", false, () -> {
            page = Math.min(Apps.PAGES - 1, page + 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + c.w - 44, by, 40, 12, edit ? Lang.t("Done") : Lang.t("Edit"), edit, () -> {
            edit = !edit;
            selected = -1;
            c.rebuild();
        }));
    }

    private void tap(PhoneContext c, int slot, String id, int[] rect) {
        List<String> layout = c.profile().layout;
        if (edit) {
            if (selected < 0) {
                if (!id.isEmpty()) selected = slot;
            } else {
                String a = layout.get(selected), b = layout.get(slot);
                layout.set(selected, b);
                layout.set(slot, a);
                selected = -1;
                JsonObject o = new JsonObject();
                JsonArray arr = new JsonArray();
                layout.forEach(arr::add);
                o.add("layout", arr);
                c.send("set_layout", o);
            }
            c.rebuild();
        } else if (!id.isEmpty()) {
            c.screen.openApp(id, rect);
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        int sc = 4;
        int x = c.x + (c.w - Draw.bigWidth(time, sc)) / 2;
        Draw.bigText(g, time, x + 1, c.y + 7, sc, 0x66000000);
        Draw.bigText(g, time, x, c.y + 6, sc, 0xFFFFFFFF);
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag(Lang.current())));
        Draw.shadow(g, c.font(), Draw.fit(c.font(), date, c.w - 6), c.x + (c.w - Math.min(c.w - 6, Draw.width(c.font(), date))) / 2, c.y + 29, 0xFFFFFFFF);
    }
}

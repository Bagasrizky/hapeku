package com.smartphonemod.client;

import com.smartphonemod.ModItems;
import com.smartphonemod.client.ui.AppIcons;
import com.smartphonemod.client.ui.Draw;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Banner notifikasi di atas hotbar (ikon aplikasi + teks) dan riwayat untuk panel notifikasi. */
public final class NotificationHud {
    public static final class Note {
        public final String app, title;
        public String text;
        public long time;
        public int count = 1;

        Note(String app, String title, String text, long time) {
            this.app = app;
            this.title = title;
            this.text = text;
            this.time = time;
        }
    }

    public static final List<Note> HISTORY = new ArrayList<>();
    private static Note banner;
    private static long shownAt, until;

    private NotificationHud() {}

    public static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, ModItems.id("notifications"), NotificationHud::extract);
    }

    public static void clear() {
        HISTORY.clear();
        banner = null;
    }

    /** Notifikasi nyata: masuk panel + banner. Pesan beruntun dari pengirim sama digabung ("2 new messages"). */
    public static void post(String app, String title, String text) {
        long now = System.currentTimeMillis();
        Note last = HISTORY.isEmpty() ? null : HISTORY.get(HISTORY.size() - 1);
        Note n;
        if (last != null && last.app.equals(app) && last.title.equals(title) && now - last.time < 10000) {
            last.count++;
            last.text = text;
            last.time = now;
            n = last;
        } else {
            n = new Note(app, title, text, now);
            HISTORY.add(n);
            while (HISTORY.size() > 40) HISTORY.remove(0);
        }
        show(n);
    }

    /** Banner sementara tanpa masuk riwayat (konfirmasi, error). */
    public static void flash(String app, String title, String text) {
        show(new Note(app, title, text, System.currentTimeMillis()));
    }

    private static void show(Note n) {
        if (ClientState.profile.settings.dnd) return;
        banner = n;
        shownAt = System.currentTimeMillis();
        until = shownAt + 4500;
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker dt) {
        Note n = banner;
        long now = System.currentTimeMillis();
        if (n == null || now > until) return;
        Minecraft mc = Minecraft.getInstance();
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        int w = Math.min(176, sw - 16), h = 28;
        int x = (sw - w) / 2;
        float in = Math.min(1f, (now - shownAt) / 180f), out = Math.min(1f, (until - now) / 250f);
        int slide = (int) ((1f - in) * 14);
        int y = sh - 76 + slide;
        int a = (int) (0xE6 * Math.min(in, out));
        Draw.rrect(g, x, y, w, h, 7, (a << 24) | 0x14161C);
        AppIcons.draw(g, n.app.equals("system") ? "settings" : n.app, x + 5, y + 5, 18, ClientState.profile.settings);
        String line2 = n.count > 1 ? n.count + " " + Lang.t(n.app.equals("messages") ? "new messages" : "new notifications") : n.text;
        Draw.text(g, mc.font, Draw.fit(mc.font, n.title, w - 34), x + 28, y + 5, 0xFFFFFFFF);
        Draw.text(g, mc.font, Draw.fit(mc.font, line2, w - 34), x + 28, y + 16, 0xFFB4BCCB);
    }
}

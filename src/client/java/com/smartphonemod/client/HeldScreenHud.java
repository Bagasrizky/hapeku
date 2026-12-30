package com.smartphonemod.client;

import com.smartphonemod.ModItems;
import com.smartphonemod.client.ui.AppIcons;
import com.smartphonemod.client.ui.AvatarFace;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.data.PhoneProfile;
import com.smartphonemod.data.PhoneSettings;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Layar HP yang tampil langsung di model HP yang dipegang (first person), tanpa membuka GUI.
 *
 * Minecraft tidak memungkinkan menggambar GUI hidup di permukaan model item tanpa mixin, jadi layar digambar sebagai
 * HUD tepat di atas layar model. Posisinya DIHITUNG dari transform model (TX/TY/TZ/S di bawah, harus sama dengan
 * "firstperson_lefthand" di tools/generate_assets.py) memakai proyeksi kamera, jadi menempel di model.
 * Hanya tampilan; tekan R untuk mode kursor. Jika FOV game bukan 70, ubah FOV di bawah.
 */
public final class HeldScreenHud {
    // = transform model di tangan kiri (translation x dibalik oleh Minecraft untuk tangan kiri)
    private static final double TX = -2.3, TY = 6.8, TZ = 2.7, S = 0.42;
    /** FOV vertikal (derajat). */
    private static final double FOV = 70.0;

    private HeldScreenHud() {}

    public static void register() {
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, ModItems.id("held_screen"), HeldScreenHud::extract);
    }

    /** Persegi layar model di koordinat GUI: {x0, y0, x1, y1}. */
    private static int[] screenRect(int sw, int sh) {
        double f = 0.5 / Math.tan(Math.toRadians(FOV / 2));            // satuan: tinggi layar
        double cx = -0.56 - TX / 16.0, cy = -0.52 + TY / 16.0, cz = -0.72 + TZ / 16.0;   // pusat model di ruang kamera
        double d = -(cz + 0.65 * S / 16.0);                            // permukaan layar sedikit lebih dekat dari pusat
        double hw = 3.6 * S / 16.0, hh = 7.1 * S / 16.0;               // setengah lebar/tinggi layar pada model
        return new int[]{
                (int) Math.round(sw / 2.0 + f * sh * (cx - hw) / d), (int) Math.round(sh / 2.0 - f * sh * (cy + hh) / d),
                (int) Math.round(sw / 2.0 + f * sh * (cx + hw) / d), (int) Math.round(sh / 2.0 - f * sh * (cy - hh) / d)};
    }

    private static void extract(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || PhoneScreen.current != null || !HandController.firstPerson(mc)) return;
        var off = mc.player.getOffhandItem();
        if (!off.is(ModItems.SMARTPHONE)) return;
        PhoneProfile pr = ClientState.profile;
        PhoneSettings st = pr.settings;
        if (!st.heldScreen) return;
        int[] r = screenRect(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        int x = r[0], y = r[1], w = r[2] - r[0], h = r[3] - r[1];
        if (w < 20 || h < 30) return;
        var f = mc.font;
        if (pr.battery <= 0.01f) {
            g.fill(x, y, x + w, y + h, 0xFF000000);
            return;
        }
        if (!st.setupDone) {
            g.fill(x, y, x + w, y + h, 0xFF111827);
            Draw.ctext(g, f, "R", x + w / 2, y + h / 2 - 4, 0xFFFFFFFF);
            return;
        }
        ClientState.CallInfo call = ClientState.call;
        if (call != null) {
            drawCall(g, f, call, x, y, w, h);
            return;
        }
        int[] wp = PhoneSettings.WALLPAPERS[st.wallpaper];
        g.fillGradient(x, y, x + w, y + h, Draw.argb(wp[0]), Draw.argb(wp[1]));
        Draw.text(g, f, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), x + 4, y + 3, 0xFFFFFFFF);
        Draw.rtext(g, f, DeviceBattery.label(), x + w - 4, y + 3, pr.battery < 20 ? 0xFFEF4444 : 0xFFFFFFFF);
        int cols = 4, cell = w / cols, icon = Math.max(8, Math.min(16, cell - 4));
        List<String> layout = pr.layout;
        for (int i = 0; i < 16 && i < layout.size(); i++) {
            String id = layout.get(i);
            if (id.isEmpty()) continue;
            int ix = x + (i % cols) * cell + (cell - icon) / 2, iy = y + 18 + (i / cols) * (icon + 8);
            AppIcons.draw(g, id, ix, iy, icon, st);
        }
        int unread = pr.unreadMessages();
        if (unread > 0) {
            Draw.rrect(g, x + w - 14, y + h - 14, 11, 11, 5, 0xFFEF4444);
            Draw.ctext(g, f, unread > 9 ? "+" : String.valueOf(unread), x + w - 8, y + h - 12, 0xFFFFFFFF);
        }
        Draw.ctext(g, f, "R", x + w / 2, y + h - 11, 0x88FFFFFF);
    }

    /** Layar panggilan seperti di aplikasi telepon: avatar besar bila video call. */
    private static void drawCall(GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, ClientState.CallInfo call, int x, int y, int w, int h) {
        boolean active = "active".equals(call.state);
        g.fill(x, y, x + w, y + h, 0xFF0B1220);
        int paneH = h - 40;
        if (active && ClientState.videoMode) {
            AvatarFace.draw(g, f, call.uuid, call.name, x + 2, y + 2, w - 4, paneH);
        } else {
            int cx = x + w / 2;
            Draw.rrect(g, cx - 14, y + 14, 28, 28, 14, Draw.argb(0x3B82F6));
            Draw.ctext(g, f, call.name.isEmpty() ? "?" : call.name.substring(0, 1).toUpperCase(), cx, y + 24, 0xFFFFFFFF);
            Draw.ctext(g, f, Draw.fit(f, call.name, w - 4), cx, y + 48, 0xFFFFFFFF);
        }
        String status = active ? Fmt.mmss((System.currentTimeMillis() - call.activeSince) / 1000)
                : (call.state.equals("incoming") ? Lang.t("Incoming call...") : Lang.t("Calling..."));
        Draw.ctext(g, f, status, x + w / 2, y + h - 36, 0xFFB4BCCB);
        // tombol (hiasan; tekan R untuk mengoperasikan)
        int by = y + h - 24, cx = x + w / 2;
        if (call.state.equals("incoming")) {
            Draw.rrect(g, cx - 22, by, 16, 16, 8, 0xFFDC2626);
            Draw.rrect(g, cx + 6, by, 16, 16, 8, 0xFF16A34A);
        } else {
            Draw.rrect(g, cx - 8, by, 16, 16, 8, 0xFFDC2626);
            g.fill(cx - 4, by + 8, cx + 4, by + 10, 0xFFFFFFFF);
        }
    }
}

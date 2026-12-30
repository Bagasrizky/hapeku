package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.PhoneScreen;
import com.smartphonemod.client.compat.HudCompat;
import com.smartphonemod.client.compat.PhotoTextures;
import com.smartphonemod.client.compat.ScreenshotCompat;
import com.smartphonemod.client.compat.SoundCompat;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Camera: layar menjadi viewfinder transparan. Saat shutter ditekan, layar ditutup beberapa tick
 * agar HUD telepon tidak ikut terfoto, frame diambil, lalu telepon dibuka kembali.
 */
public class CameraApp implements PhoneApp {
    private static int captureIn;
    private static int reopenIn;
    private static Path pending;
    private static float[] frame = {0, 0, 1, 1};
    private static boolean hidden, prevHide, capturing;
    private Path latest;

    @Override
    public void init(PhoneContext c) {
        hideHud(true);
        List<Path> photos = PhotoTextures.list(false);
        latest = photos.isEmpty() ? null : photos.get(0);
        int cx = c.x + c.w / 2, by = c.y + c.h - 34;
        c.add(Ui.hit(cx - 14, by, 28, 28, () -> shoot(c), (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), 28, 28, 14, 0xFFFFFFFF);
            int in = hov ? 4 : 3;
            Draw.rrect(g, b.getX() + in, b.getY() + in, 28 - 2 * in, 28 - 2 * in, 14 - in, 0xFF1F2937);
            Draw.rrect(g, b.getX() + in + 1, b.getY() + in + 1, 28 - 2 * in - 2, 28 - 2 * in - 2, 14 - in - 1, 0xFFFFFFFF);
        }));
        final Path last = latest;
        c.add(Ui.hit(c.x + 8, by + 4, 24, 20, () -> c.open("gallery"), (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), 24, 20, 3, 0xFF374151);
            var tex = PhotoTextures.get(last, 96);
            if (tex != null) Draw.photo(g, tex.id(), tex.w(), tex.h(), b.getX() + 1, b.getY() + 1, 22, 18, true);
        }));
    }

    private void shoot(PhoneContext c) {
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        pending = PhotoTextures.photosDir().resolve("photo_" + stamp + ".png");
        captureIn = 4;
        capturing = true;
        PhoneScreen.keepUnlocked(20000);
        // area viewfinder (potret) dalam pecahan layar -> foto = persis yang terlihat lewat viewfinder
        Minecraft mc = Minecraft.getInstance();
        float gw = mc.getWindow().getGuiScaledWidth(), gh = mc.getWindow().getGuiScaledHeight();
        frame = new float[]{c.x / gw, c.y / gh, c.w / gw, (c.h - 38) / gh};
        c.screen.closeNow();
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        int x0 = c.x, y0 = c.y, x1 = c.x + c.w, y1 = c.y + c.h - 38;
        int w = x1 - x0, h = y1 - y0;
        int line = 0x55FFFFFF;
        g.fill(x0 + w / 3, y0, x0 + w / 3 + 1, y1, line);
        g.fill(x0 + 2 * w / 3, y0, x0 + 2 * w / 3 + 1, y1, line);
        g.fill(x0, y0 + h / 3, x1, y0 + h / 3 + 1, line);
        g.fill(x0, y0 + 2 * h / 3, x1, y0 + 2 * h / 3 + 1, line);
        int cl = 0xFFFFFFFF;
        for (int[] p : new int[][]{{x0 + 4, y0 + 4, 1, 1}, {x1 - 4, y0 + 4, -1, 1}, {x0 + 4, y1 - 4, 1, -1}, {x1 - 4, y1 - 4, -1, -1}}) {
            g.fill(Math.min(p[0], p[0] + 10 * p[2]), p[1], Math.max(p[0], p[0] + 10 * p[2]), p[1] + 1, cl);
            g.fill(p[0], Math.min(p[1], p[1] + 10 * p[3]), p[0] + 1, Math.max(p[1], p[1] + 10 * p[3]), cl);
        }
        g.fill(x0, y1, x1, c.y + c.h, 0xFF000000);
        Draw.ctext(g, c.font(), Lang.t("PHOTO"), c.x + c.w / 2, c.y + c.h - 44 + 0, 0xFFFDE68A);
    }

    @Override
    public void onClose(PhoneContext c) {
        releaseHud(false);
    }

    /** HUD (hotbar dll) disembunyikan selama kamera dipakai dan saat memotret. */
    public static void hideHud(boolean on) {
        Minecraft mc = Minecraft.getInstance();
        if (on && !hidden) {
            prevHide = HudCompat.isHidden(mc);
            HudCompat.setHidden(mc, true);
            hidden = true;
        }
    }

    public static void releaseHud(boolean force) {
        if (capturing && !force) return;
        if (hidden) {
            HudCompat.setHidden(Minecraft.getInstance(), prevHide);
            hidden = false;
        }
    }

    /** Dipanggil ClientTicker setiap tick (aktif walau layar sudah tertutup). */
    public static void globalTick(Minecraft mc) {
        if (captureIn > 0 && --captureIn == 0 && pending != null) {
            boolean ok = ScreenshotCompat.capture(mc, pending, frame[0], frame[1], frame[2], frame[3]);
            SoundCompat.shutter();
            capturing = false;
            releaseHud(true);
            ClientState.toast(Lang.t("Camera"), ok ? Lang.t("Photo saved: ") + pending.getFileName() : Lang.t("Could not take the photo (see log)"));
            pending = null;
            reopenIn = 6;
        }
        if (reopenIn > 0 && --reopenIn == 0 && mc.player != null) PhoneScreen.open("camera");
    }
}

package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.NotificationHud;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.ui.AppIcons;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.SecretInput;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.data.LockUtil;
import com.smartphonemod.data.PhoneSettings;
import com.smartphonemod.ModItems;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.client.ui.UiFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Layar kunci: geser, pola, PIN, atau sandi. 5 kali salah = terkunci 30 detik. */
public class LockApp implements PhoneApp {
    private static int fails;
    private static long lockedUntil;

    private SecretInput input;
    private boolean pendingUnlock;

    /** Area geser transparan; tampilannya (panah, teks, garis) digambar di sini. */
    private static final class UnlockSlider extends AbstractSliderButton {
        private final Runnable onUnlock;
        private boolean done;

        UnlockSlider(int x, int y, int w, int h, Runnable onUnlock) {
            super(x, y, w, h, Component.empty(), 0.0);
            this.onUnlock = onUnlock;
        }

        @Override
        protected void updateMessage() { }

        @Override
        protected void applyValue() {
            if (!done && this.value >= 0.9) {
                done = true;
                onUnlock.run();
            }
        }

        @Override
        public void extractWidgetRenderState(GuiGraphicsExtractor g, int mx, int my, float dt) {
            var f = Minecraft.getInstance().font;
            int x = getX(), y = getY(), w = getWidth();
            int lineX = x + w * 14 / 100, lineW = w * 72 / 100;
            Draw.shadow(g, f, Lang.t("Swipe to unlock"), x + (w - Draw.width(f, Lang.t("Swipe to unlock"))) / 2 + 5, y + 4, 0xFFFFFFFF);
            icon(g, "chevron", x + w * 8 / 100 + (int) (this.value * w * 0.7), y + 3, 11);
            g.fill(lineX, y + 17, lineX + lineW, y + 18, 0x55FFFFFF);
            g.fill(lineX, y + 17, lineX + (int) (lineW * this.value), y + 18, 0xFFFFFFFF);
        }
    }

    private static void icon(GuiGraphicsExtractor g, String name, int x, int y, int s) {
        g.blit(RenderPipelines.GUI_TEXTURED, ModItems.id("textures/gui/lock/" + name + ".png"), x, y, 0, 0, s, s, 64, 64, 64, 64);
    }

    private boolean locked() {
        return System.currentTimeMillis() < lockedUntil;
    }

    @Override
    public void init(PhoneContext c) {
        PhoneSettings st = c.profile().settings;
        int x = c.x + 6, w = c.w - 12, y = c.y + Math.min(122, c.h * 38 / 100);
        if (locked()) return;
        if (st.lockType.equals("swipe")) {
            c.add(new UnlockSlider(x, c.y + c.h * 84 / 100 - 8, w, 20, () -> pendingUnlock = true));
            int fp = Math.max(18, c.w * 12 / 100);
            c.add(Ui.hit(c.x + (c.w - fp) / 2, c.y + c.h * 93 / 100 - fp / 2, fp, fp, () -> pendingUnlock = true,
                    (bt, g, hov) -> icon(g, "fingerprint", bt.getX(), bt.getY(), bt.getWidth())));
            return;
        }
        if (input == null) input = new SecretInput(st.lockType, secret -> {
            if (LockUtil.checkLock(c.profile().settings, secret)) {
                fails = 0;
                pendingUnlock = true;
            } else {
                if (++fails >= 5) {
                    fails = 0;
                    lockedUntil = System.currentTimeMillis() + 30000;
                }
                ClientState.toast(Lang.t("Phone"), Lang.t("Wrong code"));
                input.reset();
                c.rebuild();
            }
        });
        input.init(c, x, y, w);
    }

    @Override
    public void tick(PhoneContext c) {
        if (pendingUnlock) {
            pendingUnlock = false;
            c.screen.unlock();
        } else if (locked() && System.currentTimeMillis() % 1000 < 60) {
            c.rebuild();
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        PhoneSettings st = c.profile().settings;
        int cx = c.x + c.w / 2;
        int lockSize = Math.max(14, c.w / 10);
        icon(g, "padlock", cx - lockSize / 2, c.y + c.h * 156 / 1000 - lockSize / 2, lockSize);

        // jam besar: font 36 px diskalakan agar selebar 65% layar (garis dasar font Minecraft = y + 7)
        Component clock = UiFont.clock(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        float scale = c.w * 0.65f / Math.max(1, f.width(clock));
        float bottom = c.y + c.h * 0.312f;
        g.pose().pushMatrix();
        g.pose().translate(cx - f.width(clock) * scale / 2f, bottom - 7 * scale);
        g.pose().scale(scale, scale);
        g.text(f, clock, 0, 0, 0xFFFFFFFF, false);
        g.pose().popMatrix();

        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.forLanguageTag(Lang.current())));
        Component bold = UiFont.comp(Draw.fit(f, date, c.w - 16), true);
        int dateY = c.y + c.h * 345 / 1000 - 4;
        g.text(f, bold, cx - f.width(bold) / 2, dateY, 0xFFFFFFFF, true);

        if (locked()) {
            long left = (lockedUntil - System.currentTimeMillis()) / 1000 + 1;
            Draw.ctext(g, f, Lang.t("Too many attempts. Try again in ") + left + " s", cx, dateY + 24, 0xFFEF4444);
            return;
        }
        if (input != null) {
            input.render(c, g);
            return;
        }
        // dua notifikasi terbaru
        int ny = dateY + 18, shown = 0;
        for (int i = NotificationHud.HISTORY.size() - 1; i >= 0 && shown < 2; i--, shown++) {
            NotificationHud.Note n = NotificationHud.HISTORY.get(i);
            Draw.rrect(g, c.x + 6, ny + shown * 15, c.w - 12, 14, 4, t.surface);
            AppIcons.draw(g, n.app.equals("system") ? "settings" : n.app, c.x + 8, ny + shown * 15 + 2, 10, st);
            Draw.text(g, f, Draw.fit(f, n.title + ": " + n.text, c.w - 32), c.x + 22, ny + shown * 15 + 3, t.text);
        }
    }
}

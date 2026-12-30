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

    private static final class UnlockSlider extends AbstractSliderButton {
        private final Runnable onUnlock;
        private boolean done;

        UnlockSlider(int x, int y, int w, int h, String label, Runnable onUnlock) {
            super(x, y, w, h, Component.literal(label), 0.0);
            this.onUnlock = onUnlock;
        }

        @Override
        protected void updateMessage() { }

        @Override
        protected void applyValue() {
            if (!done && this.value >= 0.97) {
                done = true;
                onUnlock.run();
            }
        }
    }

    private boolean locked() {
        return System.currentTimeMillis() < lockedUntil;
    }

    @Override
    public void init(PhoneContext c) {
        PhoneSettings st = c.profile().settings;
        int x = c.x + 6, w = c.w - 12, y = c.y + 92;
        if (locked()) return;
        if (st.lockType.equals("swipe")) {
            c.add(new UnlockSlider(x, c.y + c.h - 30, w, 18, Lang.t("Slide to unlock"), () -> pendingUnlock = true));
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
        int cx = c.x + c.w / 2;
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
        Draw.bigText(g, time, cx - Draw.bigWidth(time, 5) / 2, c.y + 12, 5, 0xFFFFFFFF);
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag(Lang.current())));
        Draw.ctext(g, f, Draw.fit(f, date, c.w - 8), cx, c.y + 46, 0xFFFFFFFF);
        // dua notifikasi terbaru
        int ny = c.y + 58, shown = 0;
        PhoneSettings st = c.profile().settings;
        for (int i = NotificationHud.HISTORY.size() - 1; i >= 0 && shown < 2; i--, shown++) {
            NotificationHud.Note n = NotificationHud.HISTORY.get(i);
            Draw.rrect(g, c.x + 6, ny + shown * 15, c.w - 12, 14, 4, t.surface);
            AppIcons.draw(g, n.app.equals("system") ? "settings" : n.app, c.x + 8, ny + shown * 15 + 2, 10, st);
            Draw.text(g, f, Draw.fit(f, n.title + ": " + n.text, c.w - 32), c.x + 22, ny + shown * 15 + 3, t.text);
        }
        if (locked()) {
            long left = (lockedUntil - System.currentTimeMillis()) / 1000 + 1;
            Draw.ctext(g, f, Lang.t("Too many attempts. Try again in ") + left + " s", cx, c.y + 110, 0xFFEF4444);
            return;
        }
        if (input != null) input.render(c, g);
        if (st.lockType.equals("swipe")) Draw.ctext(g, f, Lang.t("Swipe to open"), cx, c.y + c.h - 44, 0xFFFFFFFF);
    }
}

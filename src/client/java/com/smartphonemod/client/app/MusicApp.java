package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.MusicPlayer;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Music: memutar piringan hitam vanilla; lanjut otomatis, shuffle, tetap berjalan di latar belakang. */
public class MusicApp implements PhoneApp {
    private int scroll;

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        int by = c.y + 40;
        int bw = (c.w - 20) / 4;
        c.add(Ui.button(t, c.x + 4, by, bw, 18, "|<", () -> {
            MusicPlayer.prev();
            c.rebuild();
        }));
        c.add(Ui.accent(t, c.x + 6 + bw, by, bw, 18, MusicPlayer.playing() ? "Stop" : "Play", t.accent, () -> {
            if (MusicPlayer.playing()) MusicPlayer.stop();
            else MusicPlayer.play(Math.max(0, MusicPlayer.index));
            c.rebuild();
        }));
        c.add(Ui.button(t, c.x + 8 + 2 * bw, by, bw, 18, ">|", () -> {
            MusicPlayer.next();
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 10 + 3 * bw, by, bw, 18, Lang.t("Shuffle"), MusicPlayer.shuffle, () -> {
            MusicPlayer.shuffle = !MusicPlayer.shuffle;
            c.rebuild();
        }));
        int rh = 16, top = c.y + 62, visible = (c.h - 62 - 20) / rh;
        scroll = Math.max(0, Math.min(scroll, MusicPlayer.IDS.length - visible));
        for (int i = 0; i < visible && scroll + i < MusicPlayer.IDS.length; i++) {
            final int idx = scroll + i;
            c.add(Ui.row(t, c.x + 4, top + i * rh, c.w - 8, rh - 1, (idx == MusicPlayer.index ? "> " : "") + MusicPlayer.NAMES[idx], "", () -> {
                MusicPlayer.play(idx);
                c.rebuild();
            }));
        }
        int py = c.y + c.h - 18;
        c.add(Ui.chip(t, c.x + 4, py, 20, 14, "^", false, () -> {
            scroll = Math.max(0, scroll - 3);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, py, 20, 14, "v", false, () -> {
            scroll += 3;
            c.rebuild();
        }));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        Draw.rrect(g, c.x + 4, c.y + 4, c.w - 8, 32, 6, t.surface);
        Draw.rrect(g, c.x + 8, c.y + 8, 24, 24, 5, Draw.argb(0xEC4899));
        Draw.ctext(g, f, "~", c.x + 20, c.y + 16, 0xFFFFFFFF);
        String title = MusicPlayer.index < 0 ? Lang.t("Pick a song") : MusicPlayer.NAMES[MusicPlayer.index];
        Draw.text(g, f, Draw.fit(f, title, c.w - 46), c.x + 38, c.y + 10, t.text);
        Draw.text(g, f, MusicPlayer.playing() ? Lang.t("Playing ") + Fmt.mmss(MusicPlayer.elapsedSeconds()) : Lang.t("Stopped"), c.x + 38, c.y + 22, t.dim);
    }
}

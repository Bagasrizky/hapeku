package com.smartphonemod.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

/** Fabrik tombol bergaya Android modern. */
public final class Ui {
    private Ui() {}

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    /** Tombol isi (surface2) dengan teks di tengah. */
    public static PhoneButton button(Theme t, int x, int y, int w, int h, String label, Runnable r) {
        return new PhoneButton(x, y, w, h, r, (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 4, hov ? Draw.mix(t.surface2, t.text, 0.12f) : t.surface2);
            Draw.ctext(g, font(), Draw.fit(font(), label, b.getWidth() - 4), b.getX() + b.getWidth() / 2, b.getY() + (b.getHeight() - 8) / 2, t.text);
        });
    }

    /** Tombol aksen (biru) atau warna kustom. */
    public static PhoneButton accent(Theme t, int x, int y, int w, int h, String label, int color, Runnable r) {
        return new PhoneButton(x, y, w, h, r, (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 4, hov ? Draw.mix(color, 0xFFFFFFFF, 0.18f) : color);
            int fg = Draw.isLight(color) ? 0xFF14171F : 0xFFFFFFFF;
            Draw.ctext(g, font(), Draw.fit(font(), label, b.getWidth() - 4), b.getX() + b.getWidth() / 2, b.getY() + (b.getHeight() - 8) / 2, fg);
        });
    }

    /** Chip yang bisa terpilih (selected = aksen). */
    public static PhoneButton chip(Theme t, int x, int y, int w, int h, String label, boolean selected, Runnable r) {
        return new PhoneButton(x, y, w, h, r, (b, g, hov) -> {
            int bg = selected ? t.accent : (hov ? Draw.mix(t.surface2, t.text, 0.12f) : t.surface2);
            Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), Math.min(8, h / 2), bg);
            int fg = selected ? 0xFFFFFFFF : t.text;
            Draw.ctext(g, font(), Draw.fit(font(), label, b.getWidth() - 4), b.getX() + b.getWidth() / 2, b.getY() + (b.getHeight() - 8) / 2, fg);
        });
    }

    /** Baris daftar: teks utama + teks kedua (redup). */
    public static PhoneButton row(Theme t, int x, int y, int w, int h, String title, String sub, Runnable r) {
        return new PhoneButton(x, y, w, h, r, (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 4, hov ? Draw.mix(t.surface, t.text, 0.10f) : t.surface);
            Font f = font();
            int tw = b.getWidth() - 8;
            if (sub == null || sub.isEmpty()) {
                Draw.text(g, f, Draw.fit(f, title, tw), b.getX() + 4, b.getY() + (b.getHeight() - 8) / 2, t.text);
            } else {
                Draw.text(g, f, Draw.fit(f, title, tw), b.getX() + 4, b.getY() + 3, t.text);
                Draw.text(g, f, Draw.fit(f, sub, tw), b.getX() + 4, b.getY() + 3 + 10, t.dim);
            }
        });
    }

    /** Swatch warna persegi. */
    public static PhoneButton swatch(Theme t, int x, int y, int s, int rgb, boolean selected, Runnable r) {
        return new PhoneButton(x, y, s, s, r, (b, g, hov) -> {
            if (selected || hov) Draw.rrect(g, b.getX() - 1, b.getY() - 1, s + 2, s + 2, 3, selected ? t.text : t.dim);
            Draw.rrect(g, b.getX(), b.getY(), s, s, 2, Draw.argb(rgb));
        });
    }

    /** Tombol kosong tanpa gambar (area sentuh), digambar sendiri oleh pemanggil. */
    public static PhoneButton hit(int x, int y, int w, int h, Runnable r, PhoneButton.Painter p) {
        return new PhoneButton(x, y, w, h, r, p);
    }
}

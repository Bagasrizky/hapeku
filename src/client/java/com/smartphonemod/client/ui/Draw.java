package com.smartphonemod.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Helper gambar 2D di atas GuiGraphicsExtractor (semua warna ARGB). */
public final class Draw {
    private Draw() {}

    public static int argb(int rgb) {
        return 0xFF000000 | (rgb & 0xFFFFFF);
    }

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    public static int shade(int rgb, float f) {
        return mix(argb(rgb), f >= 0 ? 0xFFFFFFFF : 0xFF000000, Math.abs(f));
    }

    public static boolean isLight(int rgb) {
        double l = 0.299 * ((rgb >> 16) & 255) + 0.587 * ((rgb >> 8) & 255) + 0.114 * (rgb & 255);
        return l > 170;
    }

    /** Persegi panjang dengan sudut membulat (hanya O(r) panggilan fill). */
    public static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt((double) r * r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    public static void shape(GuiGraphicsExtractor g, String shape, int x, int y, int s, int color) {
        int r = switch (shape) {
            case "circle" -> s / 2;
            case "square" -> 2;
            default -> Math.max(3, (int) (s * 0.3f));
        };
        rrect(g, x, y, s, s, r, color);
    }

    public static int width(Font f, String s) {
        return f.width(UiFont.comp(s, false));
    }

    /** Teks dengan bayangan (di atas wallpaper). */
    public static void shadow(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) {
        g.text(f, UiFont.comp(s, false), x, y, color, true);
    }

    public static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, int color) {
        g.text(f, UiFont.comp(s, false), x, y, color, false);
    }

    public static void ctext(GuiGraphicsExtractor g, Font f, String s, int cx, int y, int color) {
        g.text(f, UiFont.comp(s, false), cx - width(f, s) / 2, y, color, false);
    }

    public static void rtext(GuiGraphicsExtractor g, Font f, String s, int rx, int y, int color) {
        g.text(f, UiFont.comp(s, false), rx - width(f, s), y, color, false);
    }

    public static String fit(Font f, String s, int maxW) {
        if (width(f, s) <= maxW) return s;
        String ell = "..";
        int n = s.length();
        while (n > 0 && width(f, s.substring(0, n) + ell) > maxW) n--;
        return s.substring(0, n) + ell;
    }

    public static List<String> wrap(Font f, String s, int maxW) {
        List<String> out = new ArrayList<>();
        for (String para : s.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ", -1)) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (width(f, test) <= maxW) {
                    line = new StringBuilder(test);
                    continue;
                }
                if (line.length() > 0) out.add(line.toString());
                line = new StringBuilder();
                while (width(f, word) > maxW && word.length() > 1) {
                    int n = word.length();
                    while (n > 1 && width(f, word.substring(0, n)) > maxW) n--;
                    out.add(word.substring(0, n));
                    word = word.substring(n);
                }
                line.append(word);
            }
            out.add(line.toString());
        }
        return out;
    }


    private static final String[][] DIGITS = {
            {"111", "101", "101", "101", "111"}, {"010", "110", "010", "010", "111"}, {"111", "001", "111", "100", "111"},
            {"111", "001", "111", "001", "111"}, {"101", "101", "111", "001", "001"}, {"111", "100", "111", "001", "111"},
            {"111", "100", "111", "101", "111"}, {"111", "001", "001", "001", "001"}, {"111", "101", "111", "101", "111"},
            {"111", "101", "111", "001", "111"}};

    public static int bigWidth(String s, int scale) {
        int w = 0;
        for (char ch : s.toCharArray()) w += (ch == ':' || ch == '.' ? 1 : 3) * scale + scale;
        return Math.max(0, w - scale);
    }

    /** Teks angka besar (font piksel 3x5) untuk jam, timer, dan kalkulator. */
    public static void bigText(GuiGraphicsExtractor g, String s, int x, int y, int scale, int color) {
        int cx = x;
        for (char ch : s.toCharArray()) {
            if (ch == ':' || ch == '.') {
                int dy = ch == ':' ? 1 : 4;
                g.fill(cx, y + dy * scale, cx + scale, y + (dy + 1) * scale, color);
                if (ch == ':') g.fill(cx, y + 3 * scale, cx + scale, y + 4 * scale, color);
                cx += 2 * scale;
            } else if (ch >= '0' && ch <= '9') {
                String[] rows = DIGITS[ch - '0'];
                for (int r = 0; r < 5; r++)
                    for (int c = 0; c < 3; c++)
                        if (rows[r].charAt(c) == '1') g.fill(cx + c * scale, y + r * scale, cx + (c + 1) * scale, y + (r + 1) * scale, color);
                cx += 4 * scale;
            } else if (ch == '-') {
                g.fill(cx, y + 2 * scale, cx + 3 * scale, y + 3 * scale, color);
                cx += 4 * scale;
            } else {
                cx += 4 * scale;
            }
        }
    }

    /** Gambar tekstur (foto) mengisi kotak; cover=true memotong agar rasio terjaga. */
    public static void photo(GuiGraphicsExtractor g, Identifier tex, int tw, int th, int x, int y, int w, int h, boolean cover) {
        if (tex == null || tw <= 0 || th <= 0) return;
        int u = 0, v = 0, rw = tw, rh = th;
        int dx = x, dy = y, dw = w, dh = h;
        if (cover) {
            if ((long) tw * h > (long) th * w) {
                rw = Math.max(1, th * w / h);
                u = (tw - rw) / 2;
            } else {
                rh = Math.max(1, tw * h / w);
                v = (th - rh) / 2;
            }
        } else {
            if ((long) tw * h > (long) th * w) {
                dh = Math.max(1, th * w / tw);
                dy = y + (h - dh) / 2;
            } else {
                dw = Math.max(1, tw * h / th);
                dx = x + (w - dw) / 2;
            }
        }
        g.blit(RenderPipelines.GUI_TEXTURED, tex, dx, dy, u, v, dw, dh, rw, rh, tw, th);
    }
}

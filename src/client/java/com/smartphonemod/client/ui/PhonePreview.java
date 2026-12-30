package com.smartphonemod.client.ui;

import com.smartphonemod.data.PhoneLook;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Pratinjau 2D (tampak belakang) dari kombinasi tampilan; model 3D asli ada di item. */
public final class PhonePreview {
    private PhonePreview() {}

    public static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h, PhoneLook l) {
        int caseR = l.caseStyle.equals("none") ? 0 : 2;
        if (caseR > 0) Draw.rrect(g, x - 2, y - 2, w + 4, h + 4, 8, Draw.argb(l.caseColor));
        int fr = l.frameShape.equals("flat") ? 1 : (l.frameShape.equals("bold") ? 7 : 5);
        Draw.rrect(g, x, y, w, h, fr + 1, Draw.argb(l.frameColor));
        int in = l.frameShape.equals("bold") ? 3 : 2;
        int bx = x + in, by = y + in, bw = w - 2 * in, bh = h - 2 * in;
        int body = Draw.argb(l.bodyColor);
        Draw.rrect(g, bx, by, bw, bh, Math.max(1, fr - 1), body);
        switch (l.material) {
            case "glossy" -> {
                g.fill(bx + bw / 4, by + 2, bx + bw / 4 + 4, by + bh - 2, 0x40FFFFFF);
                g.fill(bx + bw / 4 + 6, by + 2, bx + bw / 4 + 7, by + bh - 2, 0x30FFFFFF);
            }
            case "metallic" -> {
                for (int yy = by + 2; yy < by + bh - 2; yy += 2) g.fill(bx + 1, yy, bx + bw - 1, yy + 1, 0x22FFFFFF);
            }
            case "glass" -> g.outline(bx + 1, by + 1, bw - 2, bh - 2, 0x99FFFFFF);
            case "gradient" -> g.fillGradient(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0x33FFFFFF, 0x66000000);
            case "carbon" -> {
                for (int yy = by + 2; yy < by + bh - 2; yy += 3)
                    for (int xx = bx + 2 + ((yy / 3) % 2) * 3; xx < bx + bw - 2; xx += 6) g.fill(xx, yy, xx + 3, yy + 3, 0x33000000);
            }
            default -> { }
        }
        int ac = Draw.argb(l.accentColor);
        switch (l.accent) {
            case "stripe" -> g.fill(bx + bw / 2 - 2, by + 2, bx + bw / 2 + 1, by + bh - 2, ac);
            case "dots" -> {
                for (int yy = by + bh / 2; yy < by + bh - 4; yy += 6)
                    for (int xx = bx + 4; xx < bx + bw - 4; xx += 6) g.fill(xx, yy, xx + 2, yy + 2, ac);
            }
            case "stars" -> {
                int[][] s = {{bx + 6, by + bh / 2}, {bx + bw - 8, by + bh / 2 + 8}, {bx + 8, by + bh - 10}};
                for (int[] p : s) {
                    g.fill(p[0], p[1] - 2, p[0] + 1, p[1] + 3, ac);
                    g.fill(p[0] - 2, p[1], p[0] + 3, p[1] + 1, ac);
                }
            }
            case "logo" -> {
                Draw.rrect(g, bx + bw / 2 - 5, by + bh / 2 - 2, 10, 10, 5, ac);
                Draw.rrect(g, bx + bw / 2 - 3, by + bh / 2, 6, 6, 3, body);
            }
            default -> { }
        }
        int cc = Draw.argb(l.cameraColor);
        int camW = l.cameraDesign.equals("triple") ? 18 : 12;
        int camH = l.cameraDesign.equals("single") ? 12 : 20;
        int cx = bx + 3, cy = by + 3;
        Draw.rrect(g, cx, cy, camW, camH, 3, cc);
        int lens = 0xFF0C0E14;
        switch (l.cameraDesign) {
            case "single" -> Draw.rrect(g, cx + 3, cy + 3, 6, 6, 3, lens);
            case "dual" -> {
                Draw.rrect(g, cx + 3, cy + 3, 6, 6, 3, lens);
                Draw.rrect(g, cx + 3, cy + 11, 6, 6, 3, lens);
            }
            default -> {
                Draw.rrect(g, cx + 2, cy + 3, 6, 6, 3, lens);
                Draw.rrect(g, cx + 10, cy + 3, 6, 6, 3, lens);
                Draw.rrect(g, cx + 6, cy + 11, 6, 6, 3, lens);
            }
        }
        int btn = Draw.argb(l.buttonColor);
        g.fill(x + w, y + h / 3, x + w + 2, y + h / 3 + 8, btn);
        g.fill(x + w, y + h / 3 + 12, x + w + 2, y + h / 3 + 18, btn);
    }
}

package com.smartphonemod.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Avatar wajah beranimasi (berkedip, bernapas) untuk video call; warna diturunkan dari UUID pemain. */
public final class AvatarFace {
    private static final int[] SKIN = {0xF2C9A0, 0xE0AC7E, 0xC68642, 0x8D5524, 0xFFDBAC};
    private static final int[] HAIR = {0x2B1B0E, 0x5A3825, 0xB5651D, 0x111111, 0xE6C27A, 0xA23B3B};
    private static final int[] BG = {0x1E3A8A, 0x14532D, 0x4C1D95, 0x7C2D12, 0x134E4A, 0x3F3F46};

    private AvatarFace() {}

    public static void draw(GuiGraphicsExtractor g, Font f, String uuid, String name, int x, int y, int w, int h) {
        int hash = uuid.hashCode();
        long now = System.currentTimeMillis();
        Draw.rrect(g, x, y, w, h, 8, Draw.argb(BG[Math.floorMod(hash >> 3, BG.length)]));
        int s = (int) (Math.min(w, h) * 0.62f);
        int bob = (int) Math.round(Math.sin(now / 650.0 + hash) * 1.5);
        int hx = x + (w - s) / 2, hy = y + (h - s) / 2 - 4 + bob;
        int skin = Draw.argb(SKIN[Math.floorMod(hash, SKIN.length)]);
        int hair = Draw.argb(HAIR[Math.floorMod(hash >> 5, HAIR.length)]);
        Draw.rrect(g, hx + s / 8, hy + s - 2, s - s / 4, Math.max(4, s / 5), 3, Draw.argb(0x334155));   // bahu
        Draw.rrect(g, hx, hy, s, s, s / 6, skin);
        Draw.rrect(g, hx - 1, hy - 2, s + 2, s * 3 / 8, s / 6, hair);
        boolean blink = (now / 100 + Math.floorMod(hash, 17)) % 33 == 0;
        int ew = Math.max(2, s / 8), eh = blink ? 1 : Math.max(2, s / 7);
        int ey = hy + s * 11 / 20;
        g.fill(hx + s / 4 - ew / 2, ey, hx + s / 4 + ew / 2, ey + eh, 0xFF111111);
        g.fill(hx + s * 3 / 4 - ew / 2, ey, hx + s * 3 / 4 + ew / 2, ey + eh, 0xFF111111);
        int mw = s / 3, my = hy + s * 4 / 5;
        g.fill(hx + (s - mw) / 2, my, hx + (s + mw) / 2, my + 2, 0xFF7F1D1D);
        g.fill(hx + (s - mw) / 2 - 1, my - 1, hx + (s - mw) / 2 + 1, my + 1, 0xFF7F1D1D);
        g.fill(hx + (s + mw) / 2 - 1, my - 1, hx + (s + mw) / 2 + 1, my + 1, 0xFF7F1D1D);
        Draw.ctext(g, f, Draw.fit(f, name, w - 4), x + w / 2, y + h - 11, 0xFFFFFFFF);
    }
}

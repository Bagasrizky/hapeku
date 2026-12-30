package com.smartphonemod.client.ui;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Input rahasia untuk kunci layar: PIN (keypad), pola (ketuk titik berurutan, min. 4), atau sandi (teks).
 * Dipakai oleh layar kunci dan pengaturan kunci. Hasil dikirim lewat onSubmit sebagai string.
 */
public final class SecretInput {
    private final String type;
    private final Consumer<String> onSubmit;
    private final StringBuilder pin = new StringBuilder();
    private final List<Integer> pat = new ArrayList<>();
    private String pw = "";
    private int gx, gy, cell;

    public SecretInput(String type, Consumer<String> onSubmit) {
        this.type = type;
        this.onSubmit = onSubmit;
    }

    public void reset() {
        pin.setLength(0);
        pat.clear();
        pw = "";
    }

    /** Menambah widget di area (x, y, lebar w). Mengembalikan tinggi yang dipakai. */
    public int init(PhoneContext c, int x, int y, int w) {
        Theme t = c.theme();
        switch (type) {
            case "pin" -> {
                int kw = (w - 4) / 3, kh = 18, y0 = y + 14;
                String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "<", "0", "OK"};
                gx = x;
                gy = y;
                for (int i = 0; i < 12; i++) {
                    final String k = keys[i];
                    int kx = x + (i % 3) * (kw + 2), ky = y0 + (i / 3) * (kh + 2);
                    boolean ok = k.equals("OK");
                    c.add(ok ? Ui.accent(t, kx, ky, kw, kh, k, t.accent, () -> {
                        if (pin.length() >= 4) onSubmit.accept(pin.toString());
                    }) : Ui.button(t, kx, ky, kw, kh, k, () -> {
                        if (k.equals("<")) {
                            if (pin.length() > 0) pin.setLength(pin.length() - 1);
                        } else if (pin.length() < 6) pin.append(k);
                        c.rebuild();
                    }));
                }
                return 14 + 4 * (kh + 2);
            }
            case "pattern" -> {
                cell = Math.max(20, Math.min(34, w / 3));
                gx = x + (w - 3 * cell) / 2;
                gy = y + 2;
                for (int i = 0; i < 9; i++) {
                    final int idx = i;
                    c.add(Ui.hit(gx + (i % 3) * cell, gy + (i / 3) * cell, cell, cell, () -> {
                        if (!pat.contains(idx)) pat.add(idx);
                        c.rebuild();
                    }, (b, g, hov) -> {
                        int cx = b.getX() + cell / 2, cy = b.getY() + cell / 2;
                        boolean on = pat.contains(idx);
                        Draw.rrect(g, cx - 5, cy - 5, 10, 10, 5, on ? t.accent : (hov ? t.text : t.dim));
                        if (on) Draw.rrect(g, cx - 2, cy - 2, 4, 4, 2, 0xFFFFFFFF);
                    }));
                }
                int by = gy + 3 * cell + 4, bw = (w - 4) / 2;
                c.add(Ui.button(t, x, by, bw, 16, Lang.t("Clear"), () -> {
                    pat.clear();
                    c.rebuild();
                }));
                c.add(Ui.accent(t, x + bw + 4, by, bw, 16, "OK", t.accent, () -> {
                    if (pat.size() >= 4) onSubmit.accept(patternString());
                }));
                return 3 * cell + 24;
            }
            default -> {
                EditBox box = new EditBox(c.font(), x, y + 4, w, 16, Component.literal("Password"));
                box.setMaxLength(32);
                box.setHint(Component.literal(Lang.t("Password")));
                box.setValue(pw);
                box.setResponder(s -> pw = s);
                c.add(box);
                c.screen.setFocused(box);
                c.add(Ui.accent(t, x, y + 24, w, 16, "OK", t.accent, () -> {
                    if (pw.length() >= 4) onSubmit.accept(pw);
                }));
                return 44;
            }
        }
    }

    private String patternString() {
        StringBuilder sb = new StringBuilder();
        for (int i : pat) sb.append(sb.length() == 0 ? "" : "-").append(i);
        return sb.toString();
    }

    /** Gambar titik PIN / garis pola (dipanggil sebelum widget digambar). */
    public void render(PhoneContext c, GuiGraphicsExtractor g) {
        Theme t = c.theme();
        if (type.equals("pin")) {
            int n = 6, sw = 10, total = n * sw, x0 = gx + (c.w - 12 - total) / 2;
            for (int i = 0; i < n; i++) {
                Draw.rrect(g, x0 + i * sw + 2, gy + 3, 6, 6, 3, i < pin.length() ? t.text : t.surface2);
            }
        } else if (type.equals("pattern")) {
            for (int i = 1; i < pat.size(); i++) {
                int a = pat.get(i - 1), b = pat.get(i);
                int ax = gx + (a % 3) * cell + cell / 2, ay = gy + (a / 3) * cell + cell / 2;
                int bx = gx + (b % 3) * cell + cell / 2, by = gy + (b / 3) * cell + cell / 2;
                int steps = Math.max(Math.abs(bx - ax), Math.abs(by - ay));
                for (int s = 0; s <= steps; s++) {
                    int px = ax + (bx - ax) * s / Math.max(1, steps), py = ay + (by - ay) * s / Math.max(1, steps);
                    g.fill(px - 1, py - 1, px + 1, py + 1, t.accent);
                }
            }
        }
    }
}

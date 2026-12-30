package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Random;

/**
 * Games: Block Blast. Ketuk potongan di bawah, lalu ketuk sel papan 8x8 sebagai sudut kiri-atas potongan.
 * Baris/kolom penuh terhapus (kombinasi memberi bonus). Game over bila tidak ada potongan yang muat.
 */
public class GamesApp implements PhoneApp {
    private static final String[] SHAPES = {"X", "XX", "X/X", "XXX", "X/X/X", "XXXX", "X/X/X/X", "XXXXX", "X/X/X/X/X", "XX/XX", "XXX/XXX/XXX",
            "X./XX", ".X/XX", "XX/X.", "XX/.X", "XXX/X..", "XXX/..X", "X../X../XXX", "XXX/.X."};
    private static final int[] COLORS = {0xFF3B82F6, 0xFFEF4444, 0xFF22C55E, 0xFFF59E0B, 0xFFA855F7, 0xFFEC4899, 0xFF14B8A6};
    private static final boolean[][][] PARSED = new boolean[SHAPES.length][][];
    private static final Random RND = new Random();
    private static int best;

    static {
        for (int i = 0; i < SHAPES.length; i++) {
            String[] rows = SHAPES[i].split("/");
            boolean[][] m = new boolean[rows.length][rows[0].length()];
            for (int r = 0; r < rows.length; r++) for (int k = 0; k < rows[r].length(); k++) m[r][k] = rows[r].charAt(k) == 'X';
            PARSED[i] = m;
        }
    }

    // state permainan (bertahan selama aplikasi terbuka)
    private final int[][] grid = new int[8][8];
    private final int[] piece = new int[3];       // indeks bentuk, -1 = terpakai
    private final int[] pieceColor = new int[3];
    private int sel = -1, score;
    private boolean over, started;

    private void newPieces() {
        for (int i = 0; i < 3; i++) {
            piece[i] = RND.nextInt(SHAPES.length);
            pieceColor[i] = 1 + RND.nextInt(COLORS.length);
        }
        sel = -1;
        if (!anyFits()) over = true;
    }

    private void restart() {
        for (int[] r : grid) java.util.Arrays.fill(r, 0);
        score = 0;
        over = false;
        started = true;
        newPieces();
    }

    private boolean fits(int shape, int r0, int c0) {
        boolean[][] m = PARSED[shape];
        for (int r = 0; r < m.length; r++)
            for (int k = 0; k < m[r].length; k++)
                if (m[r][k]) {
                    int rr = r0 + r, cc = c0 + k;
                    if (rr < 0 || cc < 0 || rr > 7 || cc > 7 || grid[rr][cc] != 0) return false;
                }
        return true;
    }

    private boolean anyFits() {
        for (int p = 0; p < 3; p++) {
            if (piece[p] < 0) continue;
            for (int r = 0; r < 8; r++) for (int k = 0; k < 8; k++) if (fits(piece[p], r, k)) return true;
        }
        return false;
    }

    private void place(int r0, int c0) {
        boolean[][] m = PARSED[piece[sel]];
        int cells = 0;
        for (int r = 0; r < m.length; r++)
            for (int k = 0; k < m[r].length; k++)
                if (m[r][k]) {
                    grid[r0 + r][c0 + k] = pieceColor[sel];
                    cells++;
                }
        piece[sel] = -1;
        boolean[] rows = new boolean[8], cols = new boolean[8];
        int lines = 0;
        for (int r = 0; r < 8; r++) {
            boolean full = true;
            for (int k = 0; k < 8; k++) full &= grid[r][k] != 0;
            rows[r] = full;
            if (full) lines++;
        }
        for (int k = 0; k < 8; k++) {
            boolean full = true;
            for (int r = 0; r < 8; r++) full &= grid[r][k] != 0;
            cols[k] = full;
            if (full) lines++;
        }
        for (int r = 0; r < 8; r++) for (int k = 0; k < 8; k++) if (rows[r] || cols[k]) grid[r][k] = 0;
        score += cells + lines * 10 * Math.max(1, lines);
        best = Math.max(best, score);
        sel = -1;
        if (piece[0] < 0 && piece[1] < 0 && piece[2] < 0) newPieces();
        else if (!anyFits()) over = true;
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        if (!started) restart();
        int cell = Math.max(10, Math.min(17, (c.w - 12) / 8));
        int gx = c.x + (c.w - cell * 8) / 2, gy = c.y + 14;
        for (int r = 0; r < 8; r++) {
            for (int k = 0; k < 8; k++) {
                final int rr = r, kk = k;
                c.add(Ui.hit(gx + k * cell, gy + r * cell, cell, cell, () -> {
                    if (over || sel < 0 || piece[sel] < 0 || !fits(piece[sel], rr, kk)) return;
                    place(rr, kk);
                    c.rebuild();
                }, (b, g, hov) -> {
                    int v = grid[rr][kk];
                    int col = v == 0 ? ((rr + kk) % 2 == 0 ? t.surface : t.surface2) : COLORS[v - 1];
                    Draw.rrect(g, b.getX() + 1, b.getY() + 1, cell - 2, cell - 2, 2, col);
                    if (hov && sel >= 0 && piece[sel] >= 0 && fits(piece[sel], rr, kk)) g.outline(b.getX(), b.getY(), cell, cell, t.accent);
                }));
            }
        }
        int ty = gy + cell * 8 + 6, slot = (c.w - 8) / 3;
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            c.add(Ui.hit(c.x + 4 + i * slot, ty, slot - 2, 34, () -> {
                if (piece[idx] >= 0 && !over) {
                    sel = idx;
                    c.rebuild();
                }
            }, (b, g, hov) -> {
                Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 5, t.surface);
                if (sel == idx) g.outline(b.getX(), b.getY(), b.getWidth(), b.getHeight(), t.accent);
                if (piece[idx] < 0) return;
                boolean[][] m = PARSED[piece[idx]];
                int cs = 5, w = m[0].length * cs, h = m.length * cs;
                int ox = b.getX() + (b.getWidth() - w) / 2, oy = b.getY() + (b.getHeight() - h) / 2;
                for (int r = 0; r < m.length; r++)
                    for (int k = 0; k < m[r].length; k++)
                        if (m[r][k]) Draw.rrect(g, ox + k * cs, oy + r * cs, cs - 1, cs - 1, 1, COLORS[pieceColor[idx] - 1]);
            }));
        }
        c.add(Ui.chip(t, c.x + c.w - 52, c.y + 1, 48, 12, Lang.t("Restart"), false, () -> {
            restart();
            c.rebuild();
        }));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        Draw.text(g, f, Lang.t("Score: ") + score, c.x + 6, c.y + 3, t.text);
        Draw.text(g, f, Lang.t("Best: ") + best, c.x + 6 + 66, c.y + 3, t.dim);
        if (over) {
            int cell = Math.max(10, Math.min(17, (c.w - 12) / 8));
            int gx = c.x + (c.w - cell * 8) / 2, gy = c.y + 14;
            g.fill(gx, gy + cell * 3, gx + cell * 8, gy + cell * 5, 0xCC000000);
            Draw.ctext(g, f, Lang.t("Game over"), c.x + c.w / 2, gy + cell * 4 - 8, 0xFFFFFFFF);
            Draw.ctext(g, f, Lang.t("Tap Restart"), c.x + c.w / 2, gy + cell * 4 + 2, 0xFFB4BCCB);
        }
    }
}

package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Maps: peta atas dunia di sekitar pemain dari data chunk yang sudah dimuat (warna peta vanilla), zoom, penanda pemain. */
public class MapsApp implements PhoneApp {
    private static final int N = 56;
    private static final int[] ZOOMS = {1, 2, 4, 8};
    private static int zoom = 1;
    private final int[] colors = new int[N * N];
    private final int[] heights = new int[N * N];
    private int tick = 1000;
    private int originX, originZ;

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        int by = c.y + c.h - 18;
        c.add(Ui.chip(t, c.x + 4, by, 20, 14, "-", false, () -> {
            zoom = Math.min(ZOOMS.length - 1, zoom + 1);
            tick = 1000;
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 14, "+", false, () -> {
            zoom = Math.max(0, zoom - 1);
            tick = 1000;
        }));
        c.add(Ui.button(t, c.x + 50, by, 40, 14, Lang.t("Refresh"), () -> tick = 1000));
    }

    @Override
    public void tick(PhoneContext c) {
        if (++tick >= 20) {
            tick = 0;
            sample();
        }
    }

    private void sample() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Player p = mc.player;
        if (level == null || p == null) return;
        int step = ZOOMS[zoom];
        originX = p.getBlockX() - (N / 2) * step;
        originZ = p.getBlockZ() - (N / 2) * step;
        boolean ceiling = level.dimension().toString().contains("nether");
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int py = p.getBlockY();
        for (int cz = 0; cz < N; cz++) {
            for (int cx = 0; cx < N; cx++) {
                int x = originX + cx * step, z = originZ + cz * step;
                int i = cz * N + cx;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    colors[i] = 0xFF1F2937;
                    heights[i] = 0;
                    continue;
                }
                int y;
                BlockState st = null;
                if (ceiling) {
                    y = py + 2;
                    for (int d = 0; d < 48; d++, y--) {
                        pos.set(x, y, z);
                        st = level.getBlockState(pos);
                        if (!st.isAir()) break;
                    }
                } else {
                    y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    pos.set(x, y, z);
                    st = level.getBlockState(pos);
                }
                heights[i] = y;
                int rgb = st == null || st.isAir() ? 0x111111 : st.getMapColor(level, pos).col;
                colors[i] = 0xFF000000 | (rgb == 0 ? 0x111111 : rgb);
            }
        }
        for (int cz = 1; cz < N; cz++) {
            for (int cx = 0; cx < N; cx++) {
                int i = cz * N + cx;
                int d = heights[i] - heights[i - N];
                if (heights[i] == 0 || heights[i - N] == 0) continue;
                if (d > 0) colors[i] = Draw.mix(colors[i], 0xFFFFFFFF, Math.min(0.25f, 0.08f * d));
                else if (d < 0) colors[i] = Draw.mix(colors[i], 0xFF000000, Math.min(0.30f, 0.08f * -d));
            }
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        Minecraft mc = Minecraft.getInstance();
        int cs = Math.max(1, (c.w - 8) / N);
        int mapW = cs * N;
        int x0 = c.x + (c.w - mapW) / 2, y0 = c.y + 4;
        g.fill(x0 - 1, y0 - 1, x0 + mapW + 1, y0 + mapW + 1, t.divider);
        for (int cz = 0; cz < N; cz++) {
            int run = 0;
            for (int cx = 1; cx <= N; cx++) {
                if (cx == N || colors[cz * N + cx] != colors[cz * N + run]) {
                    g.fill(x0 + run * cs, y0 + cz * cs, x0 + cx * cs, y0 + (cz + 1) * cs, colors[cz * N + run]);
                    run = cx;
                }
            }
        }
        Player me = mc.player;
        if (me == null || mc.level == null) return;
        int step = ZOOMS[zoom];
        for (Player other : mc.level.players()) {
            int px = (int) ((other.getX() - originX) / step * cs);
            int pz = (int) ((other.getZ() - originZ) / step * cs);
            if (px < 0 || pz < 0 || px >= mapW || pz >= mapW) continue;
            boolean self = other == me;
            int col = self ? 0xFFFFFFFF : 0xFFEF4444;
            g.fill(x0 + px - 1, y0 + pz - 1, x0 + px + 2, y0 + pz + 2, 0xFF000000);
            g.fill(x0 + px, y0 + pz, x0 + px + 1, y0 + pz + 1, col);
            if (self) {
                double yaw = Math.toRadians(me.getYRot());
                int dx = (int) Math.round(-Math.sin(yaw) * 4), dz = (int) Math.round(Math.cos(yaw) * 4);
                g.fill(x0 + px + dx, y0 + pz + dz, x0 + px + dx + 1, y0 + pz + dz + 1, 0xFFFDE047);
            } else {
                String n = other.getName().getString();
                g.text(c.font(), Draw.fit(c.font(), n, 50), x0 + px + 3, y0 + pz - 4, 0xFFFFFFFF, true);
            }
        }
        Draw.text(g, c.font(), "N", x0 + mapW - 8, y0 + 2, 0xFFFFFFFF);
        String info = me.getBlockX() + ", " + me.getBlockY() + ", " + me.getBlockZ() + "  1:" + step;
        Draw.ctext(g, c.font(), info, c.x + c.w / 2, y0 + mapW + 4, t.text);
        Draw.ctext(g, c.font(), Lang.t("White = you, red = other players"), c.x + c.w / 2, y0 + mapW + 14, t.dim);
    }
}

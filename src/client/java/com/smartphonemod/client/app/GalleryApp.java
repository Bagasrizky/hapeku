package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.Wallpapers;
import com.smartphonemod.client.compat.Images;
import com.smartphonemod.client.compat.PhotoTextures;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Gallery: foto dari Camera (screenshots/smartphone) dan screenshot F2; lihat, jadikan wallpaper, hapus. */
public class GalleryApp implements PhoneApp {
    private boolean all;
    private int page;
    private int viewing = -1;
    private boolean confirm, choosing;
    private List<Path> files = List.of();

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        files = PhotoTextures.list(all);
        if (viewing >= files.size()) viewing = files.size() - 1;
        if (viewing >= 0 && choosing) initTargets(c, t);
        else if (viewing >= 0) initViewer(c, t);
        else initGrid(c, t);
    }

    private void initGrid(PhoneContext c, Theme t) {
        c.add(Ui.chip(t, c.x + 4, c.y + 2, 46, 13, all ? Lang.t("All") : Lang.t("Camera"), all, () -> {
            all = !all;
            page = 0;
            PhotoTextures.releaseAll();
            c.rebuild();
        }));
        int cw = (c.w - 12) / 2, chh = 38;
        int rows = Math.max(1, (c.h - 36) / (chh + 3));
        int per = rows * 2;
        int pages = Math.max(1, (files.size() + per - 1) / per);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= files.size()) break;
            final Path p = files.get(idx);
            final int index = idx;
            int x = c.x + 4 + (i % 2) * (cw + 4), y = c.y + 20 + (i / 2) * (chh + 3);
            c.add(Ui.hit(x, y, cw, chh, () -> {
                viewing = index;
                confirm = false;
                PhotoTextures.releaseAll();
                c.rebuild();
            }, (b, g, hov) -> {
                Draw.rrect(g, b.getX(), b.getY(), cw, chh, 3, t.surface2);
                var tex = PhotoTextures.get(p, 160);
                if (tex != null) Draw.photo(g, tex.id(), tex.w(), tex.h(), b.getX(), b.getY(), cw, chh, true);
                if (hov) g.outline(b.getX(), b.getY(), cw, chh, 0xFFFFFFFF);
            }));
        }
        int by = c.y + c.h - 18;
        c.add(Ui.accent(t, c.x + 50, by, c.w - 54, 14, Lang.t("Import"), t.accent, () -> {
            boolean opened = Images.pick(p -> {
                Images.keep(p);
                all = true;
                c.rebuild();
            });
            if (!opened) ClientState.toast(Lang.t("Gallery"), Lang.t("Copy images to the folder mysmapho/import"));
            all = true;
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 4, by, 20, 14, "<", false, () -> {
            page--;
            PhotoTextures.releaseAll();
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 14, ">", false, () -> {
            page++;
            PhotoTextures.releaseAll();
            c.rebuild();
        }));
    }

    private void initTargets(PhoneContext c, Theme t) {
        final Path p = files.get(viewing);
        int by = c.y + c.h - 18, bw = (c.w - 12) / 3;
        String[] names = {"Home", "Lock", "Both"};
        for (int i = 0; i < 3; i++) {
            final Wallpapers.Target target = Wallpapers.Target.values()[i];
            c.add(Ui.accent(t, c.x + 4 + i * (bw + 2), by, bw, 14, Lang.t(names[i]), t.accent, () -> {
                choosing = false;
                Wallpapers.image(c, target, p);
                c.rebuild();
            }));
        }
    }

    private void initViewer(PhoneContext c, Theme t) {
        final Path p = files.get(viewing);
        int by = c.y + c.h - 18;
        int bw = (c.w - 16) / 4;
        c.add(Ui.chip(t, c.x + 4, by, bw, 14, "<", false, () -> step(c, -1)));
        c.add(Ui.chip(t, c.x + 6 + bw, by, bw, 14, ">", false, () -> step(c, 1)));
        c.add(Ui.accent(t, c.x + 8 + 2 * bw, by, bw + 8, 14, "Wallpaper", t.accent, () -> {
            choosing = true;
            c.rebuild();
        }));
        c.add(Ui.accent(t, c.x + 12 + 3 * bw + 8, by, bw - 8, 14, confirm ? Lang.t("Sure?") : Lang.t("Delete"), 0xFFDC2626, () -> {
            if (!confirm) {
                confirm = true;
                c.rebuild();
                return;
            }
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {
            }
            confirm = false;
            viewing = -1;
            PhotoTextures.releaseAll();
            c.rebuild();
        }));
    }

    private void step(PhoneContext c, int d) {
        viewing = Math.floorMod(viewing + d, Math.max(1, files.size()));
        confirm = false;
        PhotoTextures.releaseAll();
        c.rebuild();
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        if (viewing >= 0 && viewing < files.size()) {
            var tex = PhotoTextures.get(files.get(viewing), 640);
            int ax = c.x + 2, ay = c.y + 2, aw = c.w - 4, ah = c.h - 24;
            g.fill(ax, ay, ax + aw, ay + ah, 0xFF000000);
            if (tex != null) Draw.photo(g, tex.id(), tex.w(), tex.h(), ax, ay, aw, ah, false);
            Draw.ctext(g, c.font(), (viewing + 1) + "/" + files.size(), c.x + c.w / 2, c.y + c.h - 30 + 12 - 12, 0xFFFFFFFF);
        } else if (files.isEmpty()) {
            Draw.ctext(g, c.font(), Lang.t("No photos yet"), c.x + c.w / 2, c.y + 50, t.dim);
            Draw.ctext(g, c.font(), Lang.t("Take one with the Camera app"), c.x + c.w / 2, c.y + 62, t.dim);
        } else {
            Draw.rtext(g, c.font(), files.size() + Lang.t(" photos"), c.x + c.w - 4, c.y + 5, t.dim);
        }
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (viewing >= 0) {
            viewing = -1;
            confirm = false;
            choosing = false;
            PhotoTextures.releaseAll();
            c.rebuild();
            return true;
        }
        return false;
    }
}

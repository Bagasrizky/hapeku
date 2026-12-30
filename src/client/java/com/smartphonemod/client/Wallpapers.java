package com.smartphonemod.client;

import com.smartphonemod.ModItems;
import com.smartphonemod.client.compat.Images;
import com.smartphonemod.client.compat.PhotoTextures;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.data.Json;
import com.smartphonemod.data.PhoneSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Wallpaper home dan layar kunci. */
public final class Wallpapers {
    public enum Target { HOME, LOCK, BOTH }

    private static final Map<String, Path> PATHS = new HashMap<>();

    private Wallpapers() {}

    public static void draw(GuiGraphicsExtractor g, boolean lock, int x, int y, int w, int h) {
        PhoneSettings st = ClientState.profile.settings;
        String name = lock ? st.wallpaperLockPhoto : st.wallpaperPhoto;
        PhotoTextures.Tex t = name.isEmpty() ? null : PhotoTextures.get(PATHS.computeIfAbsent(name, PhotoTextures::resolve), 512);
        if (t != null) {
            Draw.photo(g, t.id(), t.w(), t.h(), x, y, w, h, true);
            g.fill(x, y, x + w, y + h, 0x30000000);
        } else if (lock && st.wallpaperLock == 6) {
            Draw.photo(g, ModItems.id("textures/gui/lock/wallpaper.png"), 540, 912, x, y, w, h, true);
        } else {
            int[] c = PhoneSettings.WALLPAPERS[lock ? st.wallpaperLock : st.wallpaper];
            g.fillGradient(x, y, x + w, y + h, Draw.argb(c[0]), Draw.argb(c[1]));
        }
    }

    public static void preset(PhoneContext c, Target target, int index) {
        PhoneSettings s = c.profile().settings;
        if (target != Target.LOCK) {
            s.wallpaper = index;
            s.wallpaperPhoto = "";
        }
        if (target != Target.HOME) {
            s.wallpaperLock = index;
            s.wallpaperLockPhoto = "";
        }
        save(c);
    }

    public static void image(PhoneContext c, Target target, Path file) {
        String name = Images.keep(file);
        if (name.isEmpty()) {
            ClientState.toast("Wallpaper", Lang.t("Could not use that image"));
            return;
        }
        PATHS.remove(name);
        PhoneSettings s = c.profile().settings;
        if (target != Target.LOCK) s.wallpaperPhoto = name;
        if (target != Target.HOME) s.wallpaperLockPhoto = name;
        save(c);
        ClientState.toast("Wallpaper", Lang.t("Photo set as wallpaper"));
    }

    private static void save(PhoneContext c) {
        c.send("set_settings", Json.obj(Json.GSON.toJson(c.profile().settings)));
    }
}

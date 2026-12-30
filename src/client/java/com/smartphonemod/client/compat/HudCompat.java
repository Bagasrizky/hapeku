package com.smartphonemod.client.compat;

import com.smartphonemod.SmartphoneMod;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * COMPAT: di 26.2 Options.hideGui hilang; status HUD tersembunyi ada di Minecraft.gui.hud (isHidden()).
 * Setter-nya tidak terdokumentasi, jadi dicari lewat refleksi (method setHidden/hide(boolean) atau field boolean "hid...").
 * Jika semuanya gagal, HUD tidak disembunyikan (foto kamera akan memuat HUD) dan dicatat sekali di log.
 */
public final class HudCompat {
    private static boolean warned;

    private HudCompat() {}

    private static Object hud(Minecraft mc) throws Exception {
        Object gui = mc.gui;
        for (Field f : gui.getClass().getFields()) if (f.getName().equals("hud")) return f.get(gui);
        for (Field f : gui.getClass().getDeclaredFields()) {
            if (f.getName().equals("hud")) {
                f.setAccessible(true);
                return f.get(gui);
            }
        }
        throw new NoSuchFieldException("Gui.hud");
    }

    private static void warn(Throwable t) {
        if (!warned) {
            warned = true;
            SmartphoneMod.LOGGER.warn("Tidak bisa mengatur visibilitas HUD (cek compat/HudCompat.java): {}", t.toString());
        }
    }

    public static boolean isHidden(Minecraft mc) {
        try {
            Object hud = hud(mc);
            Object r = hud.getClass().getMethod("isHidden").invoke(hud);
            return r instanceof Boolean b && b;
        } catch (Throwable t) {
            warn(t);
            return false;
        }
    }

    public static void setHidden(Minecraft mc, boolean hidden) {
        try {
            Object hud = hud(mc);
            for (Method m : hud.getClass().getMethods()) {
                if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == boolean.class
                        && (m.getName().equals("setHidden") || m.getName().equals("hide") || m.getName().equals("setHideGui"))) {
                    m.invoke(hud, hidden);
                    return;
                }
            }
            for (Class<?> k = hud.getClass(); k != null; k = k.getSuperclass()) {
                for (Field f : k.getDeclaredFields()) {
                    if (f.getType() == boolean.class && f.getName().toLowerCase().contains("hid")) {
                        f.setAccessible(true);
                        f.setBoolean(hud, hidden);
                        return;
                    }
                }
            }
            throw new NoSuchMethodException("Hud.setHidden(boolean)");
        } catch (Throwable t) {
            warn(t);
        }
    }
}

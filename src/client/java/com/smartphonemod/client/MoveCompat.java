package com.smartphonemod.client;

import com.smartphonemod.SmartphoneMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Agar pemain tetap bisa berjalan saat layar smartphone terbuka: tiap tick status tombol keyboard
 * dibaca ulang dari input fisik (KeyMapping.setAll). Dicari lewat refleksi karena tanda tangannya
 * berubah antar versi (tanpa argumen / dengan Window).
 */
public final class MoveCompat {
    private static Method setAll;
    private static boolean tried;

    private MoveCompat() {}

    public static void pump(Minecraft mc) {
        if (!tried) {
            tried = true;
            for (Method m : KeyMapping.class.getMethods()) {
                if (!m.getName().equals("setAll") || !Modifier.isStatic(m.getModifiers())) continue;
                if (m.getParameterCount() == 0 || (m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(mc.getWindow()))) {
                    setAll = m;
                    break;
                }
            }
            if (setAll == null) SmartphoneMod.LOGGER.warn("KeyMapping.setAll tidak ditemukan: jalan saat HP terbuka dinonaktifkan (lihat MoveCompat)");
        }
        if (setAll == null) return;
        try {
            if (setAll.getParameterCount() == 0) setAll.invoke(null);
            else setAll.invoke(null, mc.getWindow());
        } catch (Throwable t) {
            SmartphoneMod.LOGGER.warn("KeyMapping.setAll gagal", t);
            setAll = null;
        }
    }
}

package com.smartphonemod.client.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.smartphonemod.SmartphoneMod;
import net.minecraft.client.Minecraft;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * COMPAT: Pengambilan frame utama berubah-ubah antar versi (di 26.2 RenderTarget utama pindah ke GameRenderer),
 * jadi dicari lewat refleksi berdasarkan BENTUK method (nama Mojang tidak di-remap pada 26.x).
 * Jika gagal, aplikasi Camera menampilkan pesan dan Gallery tetap memuat screenshot F2 biasa.
 */
public final class ScreenshotCompat {
    private ScreenshotCompat() {}

    public static boolean capture(Minecraft mc, Path out, float fx, float fy, float fw, float fh) {
        try {
            Class<?> rt = Class.forName("com.mojang.blaze3d.pipeline.RenderTarget");
            Object target = find(mc, rt);
            if (target == null) {
                for (var f : mc.getClass().getFields()) {
                    if (f.getName().equals("gameRenderer")) target = find(f.get(mc), rt);
                }
            }
            if (target == null) return false;
            Class<?> shot = Class.forName("net.minecraft.client.Screenshot");
            Method m = shot.getMethod("takeScreenshot", rt, Consumer.class);
            Consumer<NativeImage> sink = img -> {
                try (img) {
                    Files.createDirectories(out.getParent());
                    int w = img.getWidth(), h = img.getHeight();
                    int cx = Math.max(0, Math.min(w - 1, (int) (fx * w))), cy = Math.max(0, Math.min(h - 1, (int) (fy * h)));
                    int cw = Math.max(1, Math.min(w - cx, (int) (fw * w))), ch = Math.max(1, Math.min(h - cy, (int) (fh * h)));
                    try (NativeImage crop = new NativeImage(cw, ch, false)) {
                        img.resizeSubRectTo(cx, cy, cw, ch, crop);
                        crop.writeToFile(out);
                    }
                } catch (Exception e) {
                    SmartphoneMod.LOGGER.error("Gagal menyimpan foto", e);
                }
            };
            m.invoke(null, target, sink);
            return true;
        } catch (Throwable t) {
            SmartphoneMod.LOGGER.error("Screenshot gagal (cek ScreenshotCompat)", t);
            return false;
        }
    }

    private static Object find(Object owner, Class<?> rt) throws Exception {
        if (owner == null) return null;
        for (Method m : owner.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && rt.isAssignableFrom(m.getReturnType())) return m.invoke(owner);
        }
        return null;
    }
}

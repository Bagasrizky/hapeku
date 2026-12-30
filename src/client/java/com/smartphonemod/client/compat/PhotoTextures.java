package com.smartphonemod.client.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.smartphonemod.ModItems;
import com.smartphonemod.SmartphoneMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** COMPAT: memuat PNG dari disk menjadi tekstur GUI (diperkecil agar hemat memori di Android). */
public final class PhotoTextures {
    public record Tex(Identifier id, int w, int h) {}

    private static final Map<String, Tex> CACHE = new HashMap<>();
    private static final Set<String> FAILED = new HashSet<>();
    private static int counter;

    private PhotoTextures() {}

    public static Path screenshotsDir() {
        return FabricLoader.getInstance().getGameDir().resolve("screenshots");
    }

    public static Path photosDir() {
        return screenshotsDir().resolve("smartphone");
    }

    /** Daftar PNG terbaru dulu. */
    public static List<Path> list(boolean all) {
        List<Path> out = new ArrayList<>();
        try {
            if (Files.isDirectory(photosDir())) try (Stream<Path> s = Files.list(photosDir())) {
                s.filter(p -> p.getFileName().toString().endsWith(".png")).forEach(out::add);
            }
            if (all && Files.isDirectory(screenshotsDir())) try (Stream<Path> s = Files.list(screenshotsDir())) {
                s.filter(p -> p.getFileName().toString().endsWith(".png")).forEach(out::add);
            }
        } catch (Exception e) {
            SmartphoneMod.LOGGER.warn("Gagal membaca folder foto", e);
        }
        out.sort((a, b) -> Long.compare(b.toFile().lastModified(), a.toFile().lastModified()));
        return out;
    }

    public static Path resolve(String name) {
        if (name == null || name.isEmpty()) return null;
        Path a = photosDir().resolve(name);
        if (Files.exists(a)) return a;
        Path b = screenshotsDir().resolve(name);
        return Files.exists(b) ? b : null;
    }

    public static Tex get(Path file, int maxW) {
        if (file == null) return null;
        String key = file + "@" + maxW;
        Tex t = CACHE.get(key);
        if (t != null) return t;
        if (FAILED.contains(key)) return null;
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage src = NativeImage.read(in);
            NativeImage use = src;
            if (src.getWidth() > maxW) {
                int nh = Math.max(1, src.getHeight() * maxW / src.getWidth());
                NativeImage dst = new NativeImage(maxW, nh, false);
                src.resizeSubRectTo(0, 0, src.getWidth(), src.getHeight(), dst);
                src.close();
                use = dst;
            }
            Identifier id = ModItems.id("photo/p" + (counter++));
            DynamicTexture tex = new DynamicTexture(() -> "smartphone_photo", use);
            Minecraft.getInstance().getTextureManager().register(id, tex);
            t = new Tex(id, use.getWidth(), use.getHeight());
            CACHE.put(key, t);
            return t;
        } catch (Throwable e) {
            SmartphoneMod.LOGGER.warn("Gagal memuat foto {}", file, e);
            FAILED.add(key);
            return null;
        }
    }

    public static void releaseAll() {
        for (Tex t : CACHE.values()) {
            try {
                Minecraft.getInstance().getTextureManager().release(t.id());
            } catch (Throwable ignored) {
            }
        }
        CACHE.clear();
    }
}

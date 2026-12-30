package com.smartphonemod.client.compat;

import com.smartphonemod.SmartphoneMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.function.Consumer;

/** COMPAT: folder gambar, dialog berkas desktop, dan konversi jpg/bmp/gif ke PNG. */
public final class Images {
    private Images() {}

    private static Path base() {
        return FabricLoader.getInstance().getGameDir().resolve("mysmapho");
    }

    /** Folder yang diisi lewat aplikasi berkas (Android). */
    public static Path importDir() {
        return dir("import");
    }

    public static Path wallpaperDir() {
        return dir("wallpapers");
    }

    private static Path dir(String n) {
        Path p = base().resolve(n);
        try {
            Files.createDirectories(p);
        } catch (IOException e) {
            SmartphoneMod.LOGGER.warn("Tidak bisa membuat folder {}", p, e);
        }
        return p;
    }

    public static boolean isImage(Path p) {
        return p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|bmp|gif)");
    }

    /** Aliran PNG dari berkas apa pun yang didukung. */
    public static InputStream png(Path file) throws IOException {
        if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")) return Files.newInputStream(file);
        var img = ImageIO.read(file.toFile());
        if (img == null) throw new IOException("format tidak didukung: " + file);
        var out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return new ByteArrayInputStream(out.toByteArray());
    }

    /** Salin permanen ke folder wallpapers; mengembalikan nama berkas atau "" bila gagal. */
    public static String keep(Path src) {
        try {
            if (!isImage(src)) return "";
            if (src.getParent() != null && src.getParent().equals(wallpaperDir())) return src.getFileName().toString();
            String n = src.getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
            if (n.length() > 60) n = n.substring(n.length() - 60);
            n = System.currentTimeMillis() + "_" + n;
            Files.copy(src, wallpaperDir().resolve(n), StandardCopyOption.REPLACE_EXISTING);
            return n;
        } catch (IOException e) {
            SmartphoneMod.LOGGER.warn("Gagal menyalin gambar {}", src, e);
            return "";
        }
    }

    /** Dialog berkas asli (desktop). false bila tidak tersedia, mis. di Android. */
    public static boolean pick(Consumer<Path> done) {
        if (System.getenv("ANDROID_ROOT") != null) return false;
        try {
            Class<?> t = Class.forName("org.lwjgl.util.tinyfd.TinyFileDialogs");
            Method open = null;
            for (Method m : t.getMethods()) {
                if (m.getName().equals("tinyfd_openFileDialog") && m.getParameterCount() == 5
                        && m.getParameterTypes()[0] == CharSequence.class) open = m;
            }
            if (open == null) return false;
            Method dialog = open;
            Thread th = new Thread(() -> {
                try {
                    Object r = dialog.invoke(null, "MySmapho", "", null, null, false);
                    if (r != null) Minecraft.getInstance().execute(() -> done.accept(Path.of((String) r)));
                } catch (Exception e) {
                    SmartphoneMod.LOGGER.warn("Dialog berkas gagal", e);
                }
            }, "mysmapho-file-dialog");
            th.setDaemon(true);
            th.start();
            return true;
        } catch (Throwable e) {
            return false;
        }
    }
}

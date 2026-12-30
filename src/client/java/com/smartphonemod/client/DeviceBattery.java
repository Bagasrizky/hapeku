package com.smartphonemod.client;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Baterai asli perangkat. Dibaca di thread latar tiap 30 detik. */
public final class DeviceBattery {
    public enum Kind { LEVEL, NONE, UNKNOWN }

    public record Reading(Kind kind, int pct, boolean charging) {}

    private static final Reading NONE = new Reading(Kind.NONE, 100, false);
    private static final Reading UNKNOWN = new Reading(Kind.UNKNOWN, 100, false);
    private static volatile Reading current = UNKNOWN;
    private static boolean started;

    private DeviceBattery() {}

    public static Reading get() {
        return current;
    }

    /** Teks untuk UI: "57%", "\u221E" (tanpa baterai) atau "--" (tak terbaca). */
    public static String label() {
        Reading r = current;
        return switch (r.kind()) {
            case LEVEL -> r.pct() + "%";
            case NONE -> "\u221E";
            case UNKNOWN -> "--";
        };
    }

    public static synchronized void start() {
        if (started) return;
        started = true;
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    current = read();
                } catch (Exception e) {
                    current = UNKNOWN;
                }
                try {
                    Thread.sleep(30_000);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "mysmapho-battery");
        t.setDaemon(true);
        t.start();
    }

    static Reading read() throws Exception {
        String os = System.getProperty("os.name", "").toLowerCase();
        boolean android = System.getenv("ANDROID_ROOT") != null || Files.exists(Path.of("/system/build.prop"));
        if (!android && os.contains("win")) {
            return windows(run("powershell", "-NoProfile", "-Command",
                    "Get-CimInstance Win32_Battery | ForEach-Object { \"$($_.EstimatedChargeRemaining);$($_.BatteryStatus)\" }"));
        }
        if (!android && os.contains("mac")) return mac(run("pmset", "-g", "batt"));
        Reading r = sysfs(Path.of("/sys/class/power_supply"));
        return android && r.kind() == Kind.NONE ? UNKNOWN : r;
    }

    static Reading windows(String out) {
        if (out.isBlank()) return NONE;
        String[] p = out.trim().split("\\R")[0].split(";");
        int status = p.length > 1 ? Integer.parseInt(p[1].trim()) : 0;
        return level(Integer.parseInt(p[0].trim()), status == 2 || (status >= 6 && status <= 9));
    }

    static Reading mac(String out) {
        Matcher m = Pattern.compile("(\\d+)%;\\s*([^;]+);").matcher(out);
        if (!m.find()) return out.contains("Now drawing from") ? NONE : UNKNOWN;
        return level(Integer.parseInt(m.group(1)), m.group(2).trim().equals("charging"));
    }

    static Reading sysfs(Path root) throws Exception {
        if (!Files.isDirectory(root)) return UNKNOWN;
        try (Stream<Path> list = Files.list(root)) {
            for (Path d : list.toList()) {
                if (!text(d.resolve("type")).equals("Battery") || text(d.resolve("scope")).equals("Device")) continue;
                String cap = text(d.resolve("capacity"));
                if (cap.isEmpty()) return UNKNOWN;
                return level(Integer.parseInt(cap), text(d.resolve("status")).equals("Charging"));
            }
        }
        return NONE;
    }

    private static Reading level(int pct, boolean charging) {
        return new Reading(Kind.LEVEL, Math.max(0, Math.min(100, pct)), charging);
    }

    private static String text(Path p) {
        try {
            return Files.readString(p).trim();
        } catch (Exception e) {
            return "";
        }
    }

    private static String run(String... cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        if (!p.waitFor(10, TimeUnit.SECONDS)) {
            p.destroyForcibly();
            throw new IllegalStateException("timeout");
        }
        if (p.exitValue() != 0) throw new IllegalStateException("exit " + p.exitValue());
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            return String.join("\n", r.lines().toList());
        }
    }
}

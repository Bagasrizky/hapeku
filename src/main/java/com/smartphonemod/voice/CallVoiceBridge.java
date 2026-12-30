package com.smartphonemod.voice;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Jembatan tanpa dependensi Simple Voice Chat: ServerLogic mengisi daftar panggilan aktif,
 * plugin voice chat (dimuat hanya jika Simple Voice Chat terpasang) membacanya.
 * Dipakai dari thread server dan thread voice chat, jadi memakai struktur thread-safe.
 */
public final class CallVoiceBridge {
    private static final Map<UUID, UUID> ACTIVE = new ConcurrentHashMap<>();

    /** true bila plugin voice chat berhasil dimuat di server ini. */
    public static volatile boolean voiceAvailable;
    /** Dipanggil plugin untuk melepas kanal audio saat panggilan selesai. */
    public static volatile Consumer<UUID> onEnded = u -> { };

    private CallVoiceBridge() {}

    public static void setActive(UUID a, UUID b) {
        ACTIVE.put(a, b);
        ACTIVE.put(b, a);
    }

    public static void clear(UUID a, UUID b) {
        ACTIVE.remove(a);
        ACTIVE.remove(b);
        onEnded.accept(a);
        onEnded.accept(b);
    }

    public static void clearAll() {
        for (UUID u : ACTIVE.keySet()) onEnded.accept(u);
        ACTIVE.clear();
    }

    /** Lawan bicara jika {@code u} sedang dalam panggilan tersambung, selain itu null. */
    public static UUID partner(UUID u) {
        return ACTIVE.get(u);
    }
}

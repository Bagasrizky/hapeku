package com.smartphonemod.client;

import com.smartphonemod.client.compat.SoundCompat;
import net.minecraft.client.resources.sounds.SoundInstance;

/** Pemutar musik: memutar suara piringan hitam vanilla. Tetap berjalan saat layar ditutup. */
public final class MusicPlayer {
    public static final String[] IDS = {"13", "cat", "blocks", "chirp", "far", "mall", "mellohi", "stal", "strad", "ward",
            "11", "wait", "otherside", "5", "relic", "pigstep", "creator", "creator_music_box", "precipice"};
    public static final String[] NAMES = {"C418 - 13", "C418 - cat", "C418 - blocks", "C418 - chirp", "C418 - far", "C418 - mall",
            "C418 - mellohi", "C418 - stal", "C418 - strad", "C418 - ward", "C418 - 11", "C418 - wait", "Lena Raine - otherside",
            "Samuel Aberg - 5", "Aaron Cherof - Relic", "Lena Raine - Pigstep", "Lena Raine - Creator", "Lena Raine - Creator (Box)",
            "Aaron Cherof - Precipice"};

    public static int index = -1;
    public static boolean shuffle;
    private static SoundInstance current;
    private static long startedAt;

    private MusicPlayer() {}

    public static boolean playing() {
        return current != null && SoundCompat.active(current);
    }

    public static void play(int i) {
        stop();
        index = Math.floorMod(i, IDS.length);
        current = SoundCompat.music("music_disc." + IDS[index]);
        startedAt = System.currentTimeMillis();
    }

    public static void stop() {
        SoundCompat.stop(current);
        current = null;
    }

    public static void next() {
        play(shuffle ? (int) (Math.random() * IDS.length) : index + 1);
    }

    public static void prev() {
        play(index - 1);
    }

    public static int elapsedSeconds() {
        return playing() ? (int) ((System.currentTimeMillis() - startedAt) / 1000) : 0;
    }

    /** Dipanggil tiap tick: lanjut ke lagu berikutnya setelah selesai. */
    public static void tick() {
        if (current != null && !SoundCompat.active(current) && System.currentTimeMillis() - startedAt > 3000) {
            next();
        }
    }
}

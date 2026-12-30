package com.smartphonemod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Kontrak sebuah aplikasi. Setiap aplikasi berdiri sendiri (class terpisah). */
public interface PhoneApp {
    /** Membuat widget. Dipanggil ulang setiap layar di-resize / data berubah (state disimpan di field aplikasi). */
    void init(PhoneContext c);

    default void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {}

    default void tick(PhoneContext c) {}

    /** true jika tombol back sudah ditangani di dalam aplikasi. */
    default boolean onBack(PhoneContext c) {
        return false;
    }

    default void onClose(PhoneContext c) {}

    /** Data dari server berubah (pesan baru, sinkronisasi, dsb). */
    default void onData(PhoneContext c) {
        c.rebuild();
    }
}

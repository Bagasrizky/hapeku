package com.smartphonemod.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** COMPAT: sejak 26.2 layar diatur lewat Minecraft.gui.setScreen. Ubah di sini bila versi lain berbeda. */
public final class ScreenCompat {
    private ScreenCompat() {}

    public static void open(Screen s) {
        Minecraft.getInstance().gui.setScreen(s);
    }

    public static void close() {
        Minecraft.getInstance().gui.setScreen(null);
    }
}

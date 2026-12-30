package com.smartphonemod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.smartphonemod.ModItems;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;

/**
 * Tombol R: inventaris -> tangan kiri -> pakai (kursor).
 * Layar hanya bisa dipakai di first person; saat dipakai pemain tetap bisa berjalan (MoveCompat).
 */
public final class HandController {
    public static KeyMapping key;

    private HandController() {}

    public static boolean firstPerson(Minecraft mc) {
        return mc.options.getCameraType().isFirstPerson();
    }

    public static void init() {
        KeyMapping.Category cat = KeyMapping.Category.register(ModItems.id("main"));
        key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.smartphone_mod.phone", InputConstants.Type.KEYSYM, InputConstants.KEY_R, cat));

        // sebelum tick: izinkan berjalan saat layar HP terbuka
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (PhoneScreen.current != null && mc.player != null) MoveCompat.pump(mc);
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) {
                if (mc.player == null) return;
                var off = mc.player.getOffhandItem();
                if (!off.is(ModItems.SMARTPHONE)) ClientState.send("hand_equip");
                else PhoneScreen.open("home");
            }
        });

        // saat layar HP terbuka, R menutup layar (HP tetap di tangan); Shift+R menyimpan
        ScreenEvents.BEFORE_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof PhoneScreen ps)) return;
            ScreenKeyboardEvents.beforeKeyPress(screen).register((s, keyEvent) -> {
                if (s.getFocused() instanceof EditBox) return;
                if (!key.matches(keyEvent)) return;
                ps.onClose();
            });
        });
    }
}

package com.smartphonemod.client.ui;

import com.smartphonemod.ModItems;
import com.smartphonemod.data.PhoneSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.Map;

/** Ikon aplikasi dari sheet milik pengguna (tools/build_assets.py). */
public final class AppIcons {
    public static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("phone", 0x22C55E), Map.entry("messages", 0x3B82F6), Map.entry("camera", 0x475569), Map.entry("gallery", 0xA855F7),
            Map.entry("browser", 0xF59E0B), Map.entry("music", 0xEC4899), Map.entry("maps", 0x14B8A6), Map.entry("notes", 0xEAB308),
            Map.entry("calculator", 0x64748B), Map.entry("settings", 0x6B7280), Map.entry("bank", 0x0EA5E9),
            Map.entry("social", 0xF43F5E), Map.entry("games", 0x8B5CF6), Map.entry("chatgjls", 0x10B981));
    public static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("phone", "Phone"), Map.entry("messages", "Messages"), Map.entry("camera", "Camera"), Map.entry("gallery", "Gallery"),
            Map.entry("browser", "Browser"), Map.entry("music", "Music"), Map.entry("maps", "Maps"), Map.entry("notes", "Notes"),
            Map.entry("calculator", "Calc"), Map.entry("settings", "Settings"), Map.entry("bank", "Bank"),
            Map.entry("social", "Social"), Map.entry("games", "Games"), Map.entry("chatgjls", "GJLS"));

    private AppIcons() {}

    public static void draw(GuiGraphicsExtractor g, String id, int x, int y, int size, PhoneSettings st) {
        Identifier tex = ModItems.id("textures/gui/app/" + (COLORS.containsKey(id) ? id : "settings") + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, tex, x, y, 0, 0, size, size, 128, 128, 128, 128);
    }
}

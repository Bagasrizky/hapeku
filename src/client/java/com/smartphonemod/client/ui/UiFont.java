package com.smartphonemod.client.ui;

import com.smartphonemod.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;

/** Font Inter (OFL, lihat assets/smartphone_mod/font/OFL.txt). */
public final class UiFont {
    private static final Style REGULAR = Style.EMPTY.withFont(new FontDescription.Resource(ModItems.id("phone")));
    private static final Style BOLD = Style.EMPTY.withFont(new FontDescription.Resource(ModItems.id("phone_bold")));

    private static final Style CLOCK = Style.EMPTY.withFont(new FontDescription.Resource(ModItems.id("phone_clock")));

    private UiFont() {}

    public static Component clock(String s) {
        return Component.literal(s).withStyle(CLOCK);
    }

    public static Component comp(String s, boolean bold) {
        return Component.literal(s).withStyle(bold ? BOLD : REGULAR);
    }
}

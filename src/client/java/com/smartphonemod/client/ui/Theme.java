package com.smartphonemod.client.ui;

public final class Theme {
    public static final Theme DARK = new Theme(true, 0xFF101218, 0xFF1C1F27, 0xFF2A2F3B, 0xFFF1F3F8, 0xFF9AA3B5, 0xFF4C8DFF, 0xFF2F3440);
    public static final Theme LIGHT = new Theme(false, 0xFFF4F6FA, 0xFFFFFFFF, 0xFFE3E8F0, 0xFF14171F, 0xFF6B7385, 0xFF2F6BFF, 0xFFD3DAE5);

    public final boolean dark;
    public final int bg, surface, surface2, text, dim, accent, divider;

    private Theme(boolean dark, int bg, int surface, int surface2, int text, int dim, int accent, int divider) {
        this.dark = dark;
        this.bg = bg;
        this.surface = surface;
        this.surface2 = surface2;
        this.text = text;
        this.dim = dim;
        this.accent = accent;
        this.divider = divider;
    }

    public static Theme of(boolean dark) {
        return dark ? DARK : LIGHT;
    }
}

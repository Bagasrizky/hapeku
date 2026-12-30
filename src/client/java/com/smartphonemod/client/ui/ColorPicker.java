package com.smartphonemod.client.ui;

import com.smartphonemod.data.PhoneLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Color picker: slider R/G/B, kolom HEX, dan swatch preset. */
public final class ColorPicker {
    private ColorPicker() {}

    static final class ChannelSlider extends AbstractSliderButton {
        private final String label;
        private final IntConsumer onChange;

        ChannelSlider(int x, int y, int w, int h, String label, int v, IntConsumer onChange) {
            super(x, y, w, h, Component.literal(label + " " + v), v / 255.0);
            this.label = label;
            this.onChange = onChange;
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + " " + Math.round(this.value * 255)));
        }

        @Override
        protected void applyValue() {
            onChange.accept((int) Math.round(this.value * 255));
        }
    }

    /**
     * Menambahkan kontrol warna ke layar. Mengembalikan tinggi yang dipakai.
     * onColor dipanggil setiap warna berubah (RGB 0xRRGGBB).
     */
    public static int build(Theme t, int x, int y, int w, int rgb, Consumer<AbstractWidget> add, IntConsumer onColor, Runnable rebuild) {
        int r = (rgb >> 16) & 255, gg = (rgb >> 8) & 255, b = rgb & 255;
        int[] cur = {r, gg, b};
        int yy = y;
        String[] names = {"R", "G", "B"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            add.accept(new ChannelSlider(x, yy, w, 12, names[i], cur[i], v -> {
                cur[idx] = v;
                onColor.accept((cur[0] << 16) | (cur[1] << 8) | cur[2]);
            }));
            yy += 14;
        }
        EditBox hex = new EditBox(Minecraft.getInstance().font, x, yy, w - 34, 14, Component.literal("HEX"));
        hex.setMaxLength(7);
        hex.setValue(String.format("#%06X", rgb & 0xFFFFFF));
        add.accept(hex);
        add.accept(Ui.accent(t, x + w - 32, yy, 32, 14, "OK", t.accent, () -> {
            String s = hex.getValue().trim().replace("#", "");
            try {
                if (s.length() == 6) {
                    onColor.accept(Integer.parseInt(s, 16));
                    rebuild.run();
                }
            } catch (NumberFormatException ignored) {
            }
        }));
        yy += 17;
        int sw = Math.max(8, (w - 7 * 3) / 8);
        for (int i = 0; i < PhoneLook.SWATCHES.length; i++) {
            int c = PhoneLook.SWATCHES[i];
            int col = i % 8, row = i / 8;
            add.accept(Ui.swatch(t, x + col * (sw + 3), yy + row * (sw + 3), sw, c, (rgb & 0xFFFFFF) == c, () -> {
                onColor.accept(c);
                rebuild.run();
            }));
        }
        yy += 2 * (sw + 3);
        return yy - y;
    }
}

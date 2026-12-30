package com.smartphonemod.client.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Tombol dengan tampilan kustom. Memakai Button vanilla supaya klik/sentuh,
 * fokus dan suara klik ditangani game (tidak perlu override event mouse).
 */
public class PhoneButton extends Button {
    public interface Painter {
        void paint(PhoneButton b, GuiGraphicsExtractor g, boolean hovered);
    }

    private final Painter painter;

    public PhoneButton(int x, int y, int w, int h, Runnable onPress, Painter painter) {
        super(x, y, w, h, Component.empty(), btn -> onPress.run(), DEFAULT_NARRATION);
        this.painter = painter;
    }

    /** Sejak 26.x extractWidgetRenderState milik AbstractButton bersifat final; isi tombol digambar lewat extractContents. */
    @Override
    public void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        painter.paint(this, g, this.isHovered());
    }
}

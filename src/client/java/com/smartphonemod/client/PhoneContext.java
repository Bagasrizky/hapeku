package com.smartphonemod.client;

import com.google.gson.JsonObject;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;

/** Akses aplikasi ke layar: area konten, tema, widget, navigasi dan jaringan. */
public final class PhoneContext {
    public final PhoneScreen screen;
    public int x, y, w, h;

    PhoneContext(PhoneScreen screen) {
        this.screen = screen;
    }

    public Theme theme() {
        return Theme.of(ClientState.profile.settings.darkTheme);
    }

    public PhoneProfile profile() {
        return ClientState.profile;
    }

    public Font font() {
        return Minecraft.getInstance().font;
    }

    public <T extends AbstractWidget> T add(T widget) {
        return screen.addContentWidget(widget);
    }

    public void rebuild() {
        screen.rebuild();
    }

    public void open(String appId) {
        screen.openApp(appId, null);
    }

    public void home() {
        screen.goHome();
    }

    public void send(String type, JsonObject data) {
        ClientState.send(type, data);
    }

    public void send(String type) {
        ClientState.send(type, null);
    }
}

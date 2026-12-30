package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.google.gson.JsonObject;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.AvatarFace;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Layar panggilan (masuk / keluar / berlangsung). Server mengatur dering, jawaban, dan durasi. */
public class CallApp implements PhoneApp {
    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        ClientState.CallInfo call = ClientState.call;
        int bw = (c.w - 24) / 2;
        int by = c.y + c.h - 40;
        if (call == null) {
            c.add(Ui.button(t, c.x + 20, c.y + 60, c.w - 40, 20, Lang.t("No call - Home"), c::home));
            return;
        }
        if (call.state.equals("incoming")) {
            c.add(Ui.accent(t, c.x + 8, by, bw, 24, Lang.t("Decline"), 0xFFDC2626, () -> {
                JsonObject o = new JsonObject();
                o.addProperty("accept", false);
                c.send("call_answer", o);
            }));
            c.add(Ui.accent(t, c.x + 16 + bw, by, bw, 24, Lang.t("Answer"), 0xFF16A34A, () -> {
                JsonObject o = new JsonObject();
                o.addProperty("accept", true);
                c.send("call_answer", o);
            }));
        } else {
            if (call.state.equals("active")) {
                c.add(Ui.chip(t, c.x + 8, by - 22, c.w - 16, 16, Lang.t(ClientState.videoMode ? "Video: ON" : "Start video"), ClientState.videoMode, () -> {
                    ClientState.videoMode = !ClientState.videoMode;
                    c.rebuild();
                }));
            }
            c.add(Ui.accent(t, c.x + 20, by, c.w - 40, 24, call.state.equals("active") ? Lang.t("End") : Lang.t("Cancel"), 0xFFDC2626, () -> c.send("call_end")));
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        ClientState.CallInfo call = ClientState.call;
        if (call == null) return;
        int cx = c.x + c.w / 2;
        if (ClientState.videoMode && call.state.equals("active")) {
            int ph = c.h - 96;
            AvatarFace.draw(g, c.font(), call.uuid, call.name, c.x + 6, c.y + 6, c.w - 12, ph);
            AvatarFace.draw(g, c.font(), c.profile().uuid, c.profile().name, c.x + c.w - 58, c.y + 6 + ph - 62, 48, 56);
            Draw.ctext(g, c.font(), Fmt.mmss((System.currentTimeMillis() - call.activeSince) / 1000), cx, c.y + ph + 10, t.text);
            Draw.ctext(g, c.font(), Lang.t("Avatar video (not a camera)"), cx, c.y + ph + 21, t.dim);
            return;
        }
        Draw.rrect(g, cx - 18, c.y + 14, 36, 36, 18, Draw.argb(0x3B82F6));
        Draw.ctext(g, c.font(), call.name.isEmpty() ? "?" : call.name.substring(0, 1).toUpperCase(), cx, c.y + 28, 0xFFFFFFFF);
        Draw.ctext(g, c.font(), Draw.fit(c.font(), call.name, c.w - 8), cx, c.y + 56, t.text);
        String status = switch (call.state) {
            case "incoming" -> Lang.t("Incoming call...");
            case "outgoing" -> Lang.t("Calling...");
            default -> Lang.t("Connected");
        };
        Draw.ctext(g, c.font(), status, cx, c.y + 68, t.dim);
        if (call.state.equals("active")) {
            String s = Fmt.mmss((System.currentTimeMillis() - call.activeSince) / 1000);
            Draw.bigText(g, s, cx - Draw.bigWidth(s, 4) / 2, c.y + 90, 4, t.text);
            if (call.voice) {
                Draw.ctext(g, c.font(), Lang.t("Voice via Simple Voice Chat"), cx, c.y + 118, 0xFF22C55E);
                Draw.ctext(g, c.font(), Lang.t("Speak into your microphone"), cx, c.y + 129, t.dim);
            } else {
                Draw.ctext(g, c.font(), Lang.t("No voice: the server has not"), cx, c.y + 118, t.dim);
                Draw.ctext(g, c.font(), Lang.t("installed Simple Voice Chat"), cx, c.y + 129, t.dim);
            }
        }
    }

    @Override
    public void onData(PhoneContext c) {
        if (ClientState.call == null) c.home();
        else c.rebuild();
    }
}

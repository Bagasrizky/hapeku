package com.smartphonemod.client.app;

import com.google.gson.JsonObject;
import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** ChatGJLS: asisten. Server menjawab (AI online bila admin mengisi config/mysmapho-ai.json, selain itu mode offline). */
public class ChatApp implements PhoneApp {
    private static final List<String[]> HISTORY = new ArrayList<>();   // {"me"|"ai", teks}
    private static boolean waiting;
    private static long waitingSince;

    private int scrollPx;
    private String draft = "";

    /** Dipanggil ClientState saat jawaban datang. */
    public static void onReply(String text) {
        HISTORY.add(new String[]{"ai", text});
        while (HISTORY.size() > 30) HISTORY.remove(0);
        waiting = false;
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        if (waiting && System.currentTimeMillis() - waitingSince > 40000) waiting = false;
        int by = c.y + c.h - 22;
        EditBox box = new EditBox(c.font(), c.x + 10, by + 4, c.w - 50, 12, Component.literal("Ask"));
        box.setMaxLength(300);
        box.setBordered(false);
        box.setHint(Component.literal(Lang.t("Ask ChatGJLS...")));
        box.setValue(draft);
        box.setResponder(s -> draft = s);
        c.add(box);
        c.screen.setFocused(box);
        c.add(Ui.hit(c.x + c.w - 28, by, 24, 20, () -> {
            String q = draft.trim();
            if (q.isEmpty() || waiting) return;
            HISTORY.add(new String[]{"me", q});
            JsonObject o = new JsonObject();
            o.addProperty("text", q);
            c.send("ai_ask", o);
            waiting = true;
            waitingSince = System.currentTimeMillis();
            draft = "";
            scrollPx = 0;
            c.rebuild();
        }, (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), 22, 20, 10, hov ? Draw.mix(0xFF10B981, 0xFFFFFFFF, 0.2f) : 0xFF10B981);
            Draw.ctext(g, c.font(), ">", b.getX() + 11, b.getY() + 6, 0xFFFFFFFF);
        }));
        c.add(Ui.chip(t, c.x + c.w - 42, c.y + 3, 18, 12, "^", false, () -> {
            scrollPx += 36;
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + c.w - 22, c.y + 3, 18, 12, "v", false, () -> {
            scrollPx = Math.max(0, scrollPx - 36);
            c.rebuild();
        }));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        g.fill(c.x, c.y, c.x + c.w, c.y + 19, t.surface);
        g.fill(c.x, c.y + 19, c.x + c.w, c.y + 20, t.divider);
        Draw.rrect(g, c.x + 4, c.y + 3, 14, 14, 7, 0xFF10B981);
        Draw.ctext(g, f, "*", c.x + 11, c.y + 6, 0xFFFFFFFF);
        Draw.text(g, f, "ChatGJLS", c.x + 22, c.y + 6, t.text);
        int by = c.y + c.h - 22;
        Draw.rrect(g, c.x + 4, by, c.w - 36, 20, 10, t.surface2);
        List<String[]> msgs = new ArrayList<>(HISTORY);
        if (msgs.isEmpty()) msgs.add(new String[]{"ai", Lang.t("Hi! I'm ChatGJLS. Ask me anything about your phone, the time, your balance or simple math.")});
        if (waiting) msgs.add(new String[]{"ai", "..."});
        int top = c.y + 22, bottom = by - 3, maxW = (int) (c.w * 0.78f) - 10;
        List<List<String>> wrapped = new ArrayList<>();
        int total = 0;
        for (String[] m : msgs) {
            List<String> w = Draw.wrap(f, m[1], maxW);
            wrapped.add(w);
            total += w.size() * 9 + 11;
        }
        scrollPx = Math.max(0, Math.min(scrollPx, Math.max(0, total - (bottom - top))));
        g.enableScissor(c.x, top, c.x + c.w, bottom);
        int y = bottom + scrollPx;
        for (int i = msgs.size() - 1; i >= 0; i--) {
            List<String> w = wrapped.get(i);
            int h = w.size() * 9 + 6;
            y -= h + 5;
            if (y + h < top || y > bottom) continue;
            boolean mine = msgs.get(i)[0].equals("me");
            int bw = 0;
            for (String s : w) bw = Math.max(bw, com.smartphonemod.client.ui.Draw.width(f, s));
            bw += 10;
            int bx = mine ? c.x + c.w - bw - 6 : c.x + 6;
            Draw.rrect(g, bx, y, bw, h, 7, mine ? 0xFF10B981 : t.surface2);
            for (int k = 0; k < w.size(); k++) Draw.text(g, f, w.get(k), bx + 5, y + 3 + k * 9, mine ? 0xFFFFFFFF : t.text);
        }
        g.disableScissor();
    }

    @Override
    public void onData(PhoneContext c) {
        c.rebuild();
    }
}

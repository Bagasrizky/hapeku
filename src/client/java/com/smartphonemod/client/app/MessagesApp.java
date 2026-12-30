package com.smartphonemod.client.app;

import com.google.gson.JsonObject;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.Lang;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Messages bergaya Android/iOS: daftar percakapan dengan avatar, pratinjau, jam, dan penanda belum dibaca;
 * obrolan dengan header, gelembung berekor, pemisah waktu, dan kolom ketik membulat + tombol kirim.
 */
public class MessagesApp implements PhoneApp {
    /** Chat yang sedang terbuka (UUID) - dipakai ClientState untuk menandai terbaca. */
    public static String openChat;
    /** Diisi aplikasi lain (mis. Phone) untuk langsung membuka chat. */
    public static String pendingChat;

    private static final int[] AVATARS = {0x3B82F6, 0xEF4444, 0x22C55E, 0xF59E0B, 0xA855F7, 0xEC4899, 0x14B8A6, 0x6366F1};

    private int scroll;
    private int chatScroll;
    private boolean composing;
    private String draft = "";

    private static int avatarColor(String uuid) {
        return Draw.argb(AVATARS[Math.floorMod(uuid.hashCode(), AVATARS.length)]);
    }

    private static void avatar(GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, String uuid, String name, int x, int y, int s) {
        Draw.rrect(g, x, y, s, s, s / 2, avatarColor(uuid));
        String ch = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        g.text(f, ch, x + (s - com.smartphonemod.client.ui.Draw.width(f, ch)) / 2, y + (s - 8) / 2, 0xFFFFFFFF, false);
    }

    private void openChatWith(PhoneContext c, String uuid) {
        openChat = uuid;
        chatScroll = 0;
        List<PhoneProfile.Message> l = c.profile().chats.get(uuid);
        boolean unread = false;
        if (l != null) for (PhoneProfile.Message m : l) {
            if (!m.read) unread = true;
            m.read = true;
        }
        if (unread) {
            JsonObject o = new JsonObject();
            o.addProperty("with", uuid);
            c.send("mark_read", o);
        }
    }

    @Override
    public void init(PhoneContext c) {
        if (pendingChat != null) {
            openChatWith(c, pendingChat);
            pendingChat = null;
        }
        Theme t = c.theme();
        if (openChat != null) initChat(c, t);
        else initList(c, t, composing);
    }

    // ------------------------------------------------------------------ daftar percakapan / pilih penerima
    private void initList(PhoneContext c, Theme t, boolean compose) {
        List<String[]> rows = new ArrayList<>();   // uuid, name, preview, time, unread
        if (!compose) {
            List<String> keys = new ArrayList<>(c.profile().chats.keySet());
            java.util.Collections.reverse(keys);
            for (String uuid : keys) {
                List<PhoneProfile.Message> l = c.profile().chats.get(uuid);
                PhoneProfile.Message last = l.isEmpty() ? null : l.get(l.size() - 1);
                int unread = 0;
                for (PhoneProfile.Message m : l) if (!m.read && !m.from.equals(c.profile().uuid)) unread++;
                rows.add(new String[]{uuid, c.profile().nameOf(uuid),
                        last == null ? "" : (last.from.equals(c.profile().uuid) ? Lang.t("You: ") : "") + last.text,
                        last == null ? "" : Fmt.shortTime(last.time), String.valueOf(unread)});
            }
        } else {
            for (PhoneProfile.Contact ct : c.profile().contacts) rows.add(new String[]{ct.uuid, ct.name, Lang.t("Contacts"), "", "0"});
            for (ClientState.PlayerEntry p : ClientState.players) {
                boolean has = false;
                for (PhoneProfile.Contact ct : c.profile().contacts) has |= ct.uuid.equals(p.uuid());
                if (!has) rows.add(new String[]{p.uuid(), p.name(), p.online() ? Lang.t("online") : "", "", "0"});
            }
        }
        int rh = 30, top = c.y + 20, visible = (c.h - 20 - 26) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - visible)));
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            String[] r = rows.get(scroll + i);
            final String uuid = r[0];
            final int unread = Integer.parseInt(r[4]);
            c.add(Ui.hit(c.x + 2, top + i * rh, c.w - 4, rh - 1, () -> {
                composing = false;
                openChatWith(c, uuid);
                c.profile().peerNames.put(uuid, r[1]);
                c.rebuild();
            }, (b, g, hov) -> {
                var f = c.font();
                if (hov) Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 6, t.surface);
                avatar(g, f, uuid, r[1], b.getX() + 4, b.getY() + 4, 22);
                Draw.text(g, f, Draw.fit(f, r[1], b.getWidth() - 70), b.getX() + 32, b.getY() + 5, t.text);
                Draw.text(g, f, Draw.fit(f, r[2], b.getWidth() - 48 - (unread > 0 ? 10 : 0)), b.getX() + 32, b.getY() + 16, unread > 0 ? t.text : t.dim);
                Draw.rtext(g, f, r[3], b.getX() + b.getWidth() - 4, b.getY() + 5, unread > 0 ? t.accent : t.dim);
                if (unread > 0) {
                    Draw.rrect(g, b.getX() + b.getWidth() - 14, b.getY() + 15, 10, 10, 5, t.accent);
                    Draw.ctext(g, f, unread > 9 ? "+" : String.valueOf(unread), b.getX() + b.getWidth() - 9, b.getY() + 16, 0xFFFFFFFF);
                }
            }));
        }
        int by = c.y + c.h - 22;
        c.add(Ui.chip(t, c.x + 4, by, 18, 16, "^", false, () -> {
            scroll = Math.max(0, scroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 24, by, 18, 16, "v", false, () -> {
            scroll++;
            c.rebuild();
        }));
        // tombol aksi mengambang (Android): pesan baru / batal
        c.add(Ui.hit(c.x + c.w - 30, by - 6, 26, 26, () -> {
            composing = !composing;
            scroll = 0;
            if (composing) c.send("request_players");
            c.rebuild();
        }, (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), 26, 26, 13, hov ? Draw.mix(t.accent, 0xFFFFFFFF, 0.2f) : t.accent);
            Draw.ctext(g, c.font(), composing ? "x" : "+", b.getX() + 13, b.getY() + 9, 0xFFFFFFFF);
        }));
    }

    // ------------------------------------------------------------------ obrolan
    private void initChat(PhoneContext c, Theme t) {
        final String peer = openChat;
        int by = c.y + c.h - 22;
        c.add(Ui.hit(c.x + 2, c.y + 1, 20, 18, () -> {
            openChat = null;
            c.rebuild();
        }, (b, g, hov) -> Draw.text(g, c.font(), "<", b.getX() + 6, b.getY() + 5, t.accent)));
        EditBox box = new EditBox(c.font(), c.x + 10, by + 4, c.w - 50, 12, Component.literal("Message"));
        box.setMaxLength(200);
        box.setBordered(false);
        box.setHint(Component.literal(Lang.t("Type a message...")));
        box.setResponder(s -> draft = s);
        box.setValue(draft);
        c.add(box);
        c.screen.setFocused(box);
        c.add(Ui.hit(c.x + c.w - 28, by, 24, 20, () -> {
            String text = draft.trim();
            if (text.isEmpty()) return;
            JsonObject o = new JsonObject();
            o.addProperty("to", peer);
            o.addProperty("text", text);
            c.send("send_message", o);
            draft = "";
            chatScroll = 0;
            c.rebuild();
        }, (b, g, hov) -> {
            Draw.rrect(g, b.getX(), b.getY(), 22, 20, 10, hov ? Draw.mix(t.accent, 0xFFFFFFFF, 0.2f) : t.accent);
            Draw.ctext(g, c.font(), ">", b.getX() + 11, b.getY() + 6, 0xFFFFFFFF);
        }));
        c.add(Ui.chip(t, c.x + c.w - 62, c.y + 3, 18, 12, "^", false, () -> {
            chatScroll += 36;
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + c.w - 42, c.y + 3, 18, 12, "v", false, () -> {
            chatScroll = Math.max(0, chatScroll - 36);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + c.w - 22, c.y + 3, 18, 12, "x", false, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("with", peer);
            c.send("delete_chat", o);
            c.profile().chats.remove(peer);
            openChat = null;
            c.rebuild();
        }));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        if (openChat == null) {
            Draw.text(g, f, Lang.t(composing ? "New message" : "Messages"), c.x + 8, c.y + 7, t.text);
            if (!composing && c.profile().chats.isEmpty()) Draw.ctext(g, f, Lang.t("No conversations yet"), c.x + c.w / 2, c.y + 60, t.dim);
            return;
        }
        String name = c.profile().nameOf(openChat);
        g.fill(c.x, c.y, c.x + c.w, c.y + 19, t.surface);
        g.fill(c.x, c.y + 19, c.x + c.w, c.y + 20, t.divider);
        avatar(g, f, openChat, name, c.x + 20, c.y + 3, 14);
        Draw.text(g, f, Draw.fit(f, name, c.w - 104), c.x + 38, c.y + 6, t.text);
        // kolom ketik membulat
        int by = c.y + c.h - 22;
        Draw.rrect(g, c.x + 4, by, c.w - 36, 20, 10, t.surface2);

        int top = c.y + 22, bottom = by - 3;
        List<PhoneProfile.Message> list = c.profile().chats.getOrDefault(openChat, List.of());
        int maxW = (int) (c.w * 0.72f) - 10;
        List<List<String>> wrapped = new ArrayList<>();
        int total = 0;
        long prev = 0;
        for (PhoneProfile.Message m : list) {
            List<String> w = Draw.wrap(f, m.text, maxW);
            wrapped.add(w);
            total += w.size() * 9 + 11 + (m.time - prev > 600000 ? 12 : 0);
            prev = m.time;
        }
        int viewH = bottom - top;
        chatScroll = Math.max(0, Math.min(chatScroll, Math.max(0, total - viewH)));
        g.enableScissor(c.x, top, c.x + c.w, bottom);
        int y = bottom + chatScroll;
        for (int i = list.size() - 1; i >= 0; i--) {
            PhoneProfile.Message m = list.get(i);
            List<String> w = wrapped.get(i);
            int h = w.size() * 9 + 6;
            y -= h + 5;
            boolean mine = m.from.equals(c.profile().uuid);
            if (y + h >= top && y <= bottom) {
                int bw = 0;
                for (String s : w) bw = Math.max(bw, com.smartphonemod.client.ui.Draw.width(f, s));
                bw += 10;
                int bx = mine ? c.x + c.w - bw - 6 : c.x + 6;
                int col = mine ? t.accent : t.surface2;
                Draw.rrect(g, bx, y, bw, h, 7, col);
                // ekor gelembung
                if (mine) g.fill(bx + bw - 4, y + h - 4, bx + bw + 1, y + h, col);
                else g.fill(bx - 1, y + h - 4, bx + 4, y + h, col);
                int fg = mine ? 0xFFFFFFFF : t.text;
                for (int k = 0; k < w.size(); k++) Draw.text(g, f, w.get(k), bx + 5, y + 3 + k * 9, fg);
            }
            long before = i > 0 ? list.get(i - 1).time : 0;
            if (m.time - before > 600000) {
                y -= 12;
                if (y + 10 >= top && y <= bottom) Draw.ctext(g, f, Fmt.shortTime(m.time) + " " + Fmt.hm(m.time), c.x + c.w / 2, y + 2, t.dim);
            }
        }
        g.disableScissor();
        if (list.isEmpty()) Draw.ctext(g, f, Lang.t("Start a conversation"), c.x + c.w / 2, c.y + 70, t.dim);
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (openChat != null) {
            openChat = null;
            chatScroll = 0;
            c.rebuild();
            return true;
        }
        if (composing) {
            composing = false;
            c.rebuild();
            return true;
        }
        return false;
    }

    @Override
    public void onClose(PhoneContext c) {
        openChat = null;
    }
}

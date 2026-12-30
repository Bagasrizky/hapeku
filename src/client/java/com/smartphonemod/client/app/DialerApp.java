package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.google.gson.JsonObject;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Fmt;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Phone: keypad (nomor 6 digit tiap pemain), daftar kontak, riwayat panggilan. */
public class DialerApp implements PhoneApp {
    private int tab;               // 0 keypad, 1 kontak, 2 riwayat
    private String dial = "";
    private int scroll;
    private boolean adding;
    private PhoneProfile.Contact detail;

    private static int numberOf(String uuid) {
        for (ClientState.PlayerEntry p : ClientState.players) if (p.uuid().equals(uuid)) return p.number();
        return 0;
    }

    private static String nameForNumber(String digits) {
        if (digits.length() != 6) return "";
        for (ClientState.PlayerEntry p : ClientState.players) if (String.valueOf(p.number()).equals(digits)) return p.name();
        return "";
    }

    private void call(PhoneContext c, String uuid, int number) {
        call(c, uuid, number, false);
    }

    private void call(PhoneContext c, String uuid, int number, boolean video) {
        JsonObject o = new JsonObject();
        o.addProperty("video", video);
        if (uuid != null) o.addProperty("to", uuid);
        else o.addProperty("number", number);
        c.send("call_start", o);
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        String[] tabs = {Lang.t("Keypad"), Lang.t("Contacts"), Lang.t("Recents")};
        int tw = c.w / 3;
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            c.add(Ui.chip(t, c.x + 2 + i * tw, c.y + 2, tw - 4, 14, tabs[i], tab == i, () -> {
                tab = idx;
                scroll = 0;
                adding = false;
                detail = null;
                c.rebuild();
            }));
        }
        switch (tab) {
            case 0 -> keypad(c, t);
            case 1 -> contacts(c, t);
            default -> recents(c, t);
        }
    }

    private void keypad(PhoneContext c, Theme t) {
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
        int kw = (c.w - 12) / 3, kh = 22;
        int y0 = c.y + 48;
        for (int i = 0; i < 12; i++) {
            final String k = keys[i];
            c.add(Ui.button(t, c.x + 4 + (i % 3) * (kw + 2), y0 + (i / 3) * (kh + 2), kw, kh, k, () -> {
                if (dial.length() < 6 && Character.isDigit(k.charAt(0))) dial += k;
                c.rebuild();
            }));
        }
        int by = y0 + 4 * (kh + 2) + 2;
        c.add(Ui.button(t, c.x + 4, by, kw, 20, Lang.t("Delete"), () -> {
            if (!dial.isEmpty()) dial = dial.substring(0, dial.length() - 1);
            c.rebuild();
        }));
        c.add(Ui.accent(t, c.x + 4 + kw + 2, by, 2 * kw + 2, 20, Lang.t("Phone"), 0xFF16A34A, () -> {
            if (dial.length() == 6) call(c, null, Integer.parseInt(dial));
            else ClientState.toast(Lang.t("Phone"), Lang.t("Number must be 6 digits"));
        }));
    }

    private void contacts(PhoneContext c, Theme t) {
        List<PhoneProfile.Contact> list = c.profile().contacts;
        if (detail != null) {
            final PhoneProfile.Contact d = detail;
            int hw = (c.w - 16) / 2;
            c.add(Ui.accent(t, c.x + 6, c.y + 80, hw, 20, Lang.t("Call"), 0xFF16A34A, () -> call(c, d.uuid, 0)));
            c.add(Ui.accent(t, c.x + 10 + hw, c.y + 80, hw, 20, Lang.t("Video call"), 0xFF0EA5E9, () -> call(c, d.uuid, 0, true)));
            c.add(Ui.accent(t, c.x + 6, c.y + 104, c.w - 12, 20, Lang.t("Send message"), t.accent, () -> {
                MessagesApp.pendingChat = d.uuid;
                c.open("messages");
            }));
            c.add(Ui.accent(t, c.x + 6, c.y + 128, c.w - 12, 20, Lang.t("Delete contact"), 0xFFDC2626, () -> {
                JsonObject o = new JsonObject();
                o.addProperty("uuid", d.uuid);
                c.send("remove_contact", o);
                detail = null;
                c.rebuild();
            }));
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        if (adding) {
            for (ClientState.PlayerEntry p : ClientState.players) {
                boolean has = false;
                for (PhoneProfile.Contact ct : list) has |= ct.uuid.equals(p.uuid());
                if (!has) rows.add(new Object[]{p.uuid(), p.name(), (p.online() ? "online" : "offline") + " - " + p.number()});
            }
        } else {
            for (PhoneProfile.Contact ct : list) rows.add(new Object[]{ct.uuid, ct.name, "No. " + numberOf(ct.uuid)});
        }
        int rh = 24, top = c.y + 20, visible = (c.h - 20 - 24) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - visible)));
        for (int i = 0; i < visible && scroll + i < rows.size(); i++) {
            Object[] r = rows.get(scroll + i);
            final String uuid = (String) r[0];
            c.add(Ui.row(t, c.x + 4, top + i * rh, c.w - 8, rh - 2, (String) r[1], (String) r[2], () -> {
                if (adding) {
                    JsonObject o = new JsonObject();
                    o.addProperty("uuid", uuid);
                    c.send("add_contact", o);
                    adding = false;
                    c.rebuild();
                } else {
                    for (PhoneProfile.Contact ct : list) if (ct.uuid.equals(uuid)) detail = ct;
                    c.rebuild();
                }
            }));
        }
        int by = c.y + c.h - 22;
        c.add(Ui.chip(t, c.x + 4, by, 20, 16, "^", false, () -> {
            scroll = Math.max(0, scroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 16, "v", false, () -> {
            scroll++;
            c.rebuild();
        }));
        c.add(Ui.accent(t, c.x + 50, by, c.w - 54, 16, adding ? Lang.t("Cancel") : Lang.t("+ Add contact"), t.accent, () -> {
            adding = !adding;
            scroll = 0;
            if (adding) c.send("request_players");
            c.rebuild();
        }));
    }

    private void recents(PhoneContext c, Theme t) {
        List<PhoneProfile.CallRecord> calls = new ArrayList<>(c.profile().calls);
        java.util.Collections.reverse(calls);
        int rh = 24, top = c.y + 20, visible = (c.h - 20 - 24) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, calls.size() - visible)));
        for (int i = 0; i < visible && scroll + i < calls.size(); i++) {
            PhoneProfile.CallRecord r = calls.get(scroll + i);
            String kind = switch (r.type) {
                case "in" -> Lang.t("Incoming");
                case "missed" -> Lang.t("Missed");
                default -> Lang.t("Outgoing");
            };
            String sub = kind + " " + Fmt.dateTime(r.time) + (r.seconds > 0 ? " " + Fmt.mmss(r.seconds) : "");
            c.add(Ui.row(t, c.x + 4, top + i * rh, c.w - 8, rh - 2, r.name, sub, () -> call(c, r.uuid, 0)));
        }
        int by = c.y + c.h - 22;
        c.add(Ui.chip(t, c.x + 4, by, 20, 16, "^", false, () -> {
            scroll = Math.max(0, scroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 16, "v", false, () -> {
            scroll++;
            c.rebuild();
        }));
        c.add(Ui.button(t, c.x + 50, by, c.w - 54, 16, Lang.t("Clear recents"), () -> c.send("clear_calls")));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        if (tab == 0) {
            Draw.rrect(g, c.x + 4, c.y + 20, c.w - 8, 26, 4, t.surface);
            String shown = dial.isEmpty() ? Lang.t("Enter a 6-digit number") : dial;
            Draw.ctext(g, f, shown, c.x + c.w / 2, c.y + 24, dial.isEmpty() ? t.dim : t.text);
            String n = nameForNumber(dial);
            if (!n.isEmpty()) Draw.ctext(g, f, n, c.x + c.w / 2, c.y + 35, t.accent);
            String mine = Lang.t("My number: ") + c.profile().number;
            Draw.ctext(g, f, mine, c.x + c.w / 2, c.y + c.h - 10, t.dim);
        } else if (tab == 1 && detail != null) {
            int cx = c.x + c.w / 2;
            Draw.rrect(g, cx - 16, c.y + 22, 32, 32, 16, Draw.argb(0x3B82F6));
            Draw.ctext(g, f, detail.name.isEmpty() ? "?" : detail.name.substring(0, 1).toUpperCase(), cx, c.y + 35, 0xFFFFFFFF);
            Draw.ctext(g, f, Draw.fit(f, detail.name, c.w - 8), cx, c.y + 57, t.text);
            Draw.ctext(g, f, "No. " + numberOf(detail.uuid), cx, c.y + 67, t.dim);
        } else if (tab == 1 && c.profile().contacts.isEmpty() && !adding) {
            Draw.ctext(g, f, Lang.t("No contacts yet"), c.x + c.w / 2, c.y + 60, t.dim);
        }
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (detail != null || adding) {
            detail = null;
            adding = false;
            c.rebuild();
            return true;
        }
        return false;
    }
}

package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import com.smartphonemod.data.PhoneProfile;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Notes: judul + hingga 10 baris per catatan, disimpan permanen di server per pemain. */
public class NotesApp implements PhoneApp {
    private static final int LINES = 10;
    private int scroll;
    private boolean editing;
    private long editId;
    private String title = "";
    private final List<String> lines = new ArrayList<>();
    private final List<EditBox> boxes = new ArrayList<>();
    private int editScroll;

    private void startEdit(PhoneProfile.Note n) {
        editing = true;
        editScroll = 0;
        editId = n == null ? 0 : n.id;
        title = n == null ? "" : n.title;
        lines.clear();
        if (n != null) lines.addAll(n.lines);
        while (lines.size() < LINES) lines.add("");
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        boxes.clear();
        if (editing) initEditor(c, t);
        else initList(c, t);
    }

    private void initList(PhoneContext c, Theme t) {
        List<PhoneProfile.Note> notes = c.profile().notes;
        int rh = 26, top = c.y + 4, visible = (c.h - 28) / rh;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, notes.size() - visible)));
        for (int i = 0; i < visible && scroll + i < notes.size(); i++) {
            PhoneProfile.Note n = notes.get(notes.size() - 1 - (scroll + i));
            String first = n.lines.stream().filter(s -> !s.isBlank()).findFirst().orElse("");
            c.add(Ui.row(t, c.x + 4, top + i * rh, c.w - 8, rh - 2, n.title.isEmpty() ? Lang.t("(untitled)") : n.title, first, () -> {
                startEdit(n);
                c.rebuild();
            }));
        }
        int by = c.y + c.h - 20;
        c.add(Ui.chip(t, c.x + 4, by, 20, 16, "^", false, () -> {
            scroll = Math.max(0, scroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 26, by, 20, 16, "v", false, () -> {
            scroll++;
            c.rebuild();
        }));
        c.add(Ui.accent(t, c.x + 50, by, c.w - 54, 16, Lang.t("+ New note"), 0xFFEAB308, () -> {
            startEdit(null);
            c.rebuild();
        }));
    }

    private void initEditor(PhoneContext c, Theme t) {
        EditBox tb = new EditBox(c.font(), c.x + 4, c.y + 3, c.w - 8, 14, Component.literal(Lang.t("Title")));
        tb.setMaxLength(40);
        tb.setHint(Component.literal(Lang.t("Title")));
        tb.setValue(title);
        tb.setResponder(s -> title = s);
        c.add(tb);
        int visible = Math.max(3, (c.h - 20 - 24) / 16);
        editScroll = Math.max(0, Math.min(editScroll, LINES - visible));
        for (int i = 0; i < visible; i++) {
            final int idx = editScroll + i;
            EditBox b = new EditBox(c.font(), c.x + 4, c.y + 20 + i * 16, c.w - 8, 14, Component.literal(Lang.t("Line ") + (idx + 1)));
            b.setMaxLength(80);
            b.setValue(lines.get(idx));
            b.setResponder(s -> lines.set(idx, s));
            c.add(b);
            boxes.add(b);
        }
        int by = c.y + c.h - 20;
        c.add(Ui.chip(t, c.x + 4, by, 18, 16, "^", false, () -> {
            editScroll = Math.max(0, editScroll - 1);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + 24, by, 18, 16, "v", false, () -> {
            editScroll++;
            c.rebuild();
        }));
        int bw = (c.w - 50) / 2;
        c.add(Ui.accent(t, c.x + 44, by, bw, 16, Lang.t("Save"), 0xFF16A34A, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("id", editId);
            o.addProperty("title", title);
            JsonArray arr = new JsonArray();
            int last = LINES - 1;
            while (last >= 0 && lines.get(last).isBlank()) last--;
            for (int i = 0; i <= last; i++) arr.add(lines.get(i));
            o.add("lines", arr);
            c.send("save_note", o);
            editing = false;
            // server menyimpan; ambil ulang profil agar daftar terbarui
            c.send("sync");
            c.rebuild();
        }));
        c.add(Ui.accent(t, c.x + 46 + bw, by, bw, 16, editId == 0 ? Lang.t("Cancel") : Lang.t("Delete"), 0xFFDC2626, () -> {
            if (editId != 0) {
                JsonObject o = new JsonObject();
                o.addProperty("id", editId);
                c.send("delete_note", o);
                c.profile().notes.removeIf(n -> n.id == editId);
            }
            editing = false;
            c.rebuild();
        }));
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        if (!editing && c.profile().notes.isEmpty()) Draw.ctext(g, c.font(), Lang.t("No notes yet"), c.x + c.w / 2, c.y + 50, c.theme().dim);
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (editing) {
            editing = false;
            c.rebuild();
            return true;
        }
        return false;
    }
}

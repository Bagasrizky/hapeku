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
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** MySmapho Social: status singkat, suka, ikuti pemain. Notifikasi masuk dari pemain yang diikuti. */
public class SocialApp implements PhoneApp {
    private static final int[] AVATARS = {0x3B82F6, 0xEF4444, 0x22C55E, 0xF59E0B, 0xA855F7, 0xEC4899, 0x14B8A6, 0x6366F1};

    private int tab;      // 0 feed, 1 discover, 2 people, 3 post
    private int scroll;   // piksel
    private String draft = "";
    private boolean requested;

    private record Card(ClientState.SocialPost post, int y, int h, List<String> lines) {}

    private List<Card> cards(PhoneContext c, List<ClientState.SocialPost> posts, int width) {
        List<Card> out = new ArrayList<>();
        int y = 0;
        for (ClientState.SocialPost p : posts) {
            List<String> w = Draw.wrap(c.font(), p.text(), width);
            int h = 14 + w.size() * 9 + 16;
            out.add(new Card(p, y, h, w));
            y += h + 3;
        }
        return out;
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        if (!requested) {
            requested = true;
            c.send("social_feed");
        }
        String[] names = {"Feed", "Discover", "People", "Post"};
        int tw = (c.w - 4) / 4;
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            c.add(Ui.chip(t, c.x + 2 + i * tw, c.y + 2, tw - 2, 14, Lang.t(names[i]), tab == i, () -> {
                tab = idx;
                scroll = 0;
                c.rebuild();
            }));
        }
        int top = c.y + 20, bottom = c.y + c.h - 24;
        if (tab == 3) {
            EditBox box = new EditBox(c.font(), c.x + 6, top + 4, c.w - 12, 16, Component.literal("Status"));
            box.setMaxLength(140);
            box.setHint(Component.literal(Lang.t("What's on your mind?")));
            box.setValue(draft);
            box.setResponder(s -> draft = s);
            c.add(box);
            c.screen.setFocused(box);
            c.add(Ui.accent(t, c.x + 6, top + 26, c.w - 12, 18, Lang.t("Post"), t.accent, () -> {
                if (draft.trim().isEmpty()) return;
                JsonObject o = new JsonObject();
                o.addProperty("text", draft.trim());
                c.send("social_post", o);
                draft = "";
                tab = 0;
                c.rebuild();
            }));
            return;
        }
        if (tab == 2) {
            List<ClientState.PlayerEntry> list = ClientState.players;
            int rh = 24, visible = (bottom - top) / rh;
            int first = Math.max(0, Math.min(scroll / rh, Math.max(0, list.size() - visible)));
            scroll = first * rh;
            for (int i = 0; i < visible && first + i < list.size(); i++) {
                ClientState.PlayerEntry p = list.get(first + i);
                boolean on = c.profile().following.contains(p.uuid());
                int y = top + i * rh;
                c.add(Ui.hit(c.x + 4, y, c.w - 8, rh - 2, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("uuid", p.uuid());
                    o.addProperty("on", !on);
                    c.send("social_follow", o);
                }, (b, g, hov) -> {
                    var f = c.font();
                    Draw.rrect(g, b.getX(), b.getY(), b.getWidth(), b.getHeight(), 5, hov ? Draw.mix(t.surface, t.text, 0.1f) : t.surface);
                    Draw.rrect(g, b.getX() + 3, b.getY() + 3, 16, 16, 8, Draw.argb(AVATARS[Math.floorMod(p.uuid().hashCode(), 8)]));
                    g.text(f, p.name().substring(0, 1).toUpperCase(), b.getX() + 8, b.getY() + 7, 0xFFFFFFFF, false);
                    Draw.text(g, f, Draw.fit(f, p.name(), b.getWidth() - 74), b.getX() + 24, b.getY() + 7, t.text);
                    Draw.rrect(g, b.getX() + b.getWidth() - 46, b.getY() + 4, 42, 14, 7, on ? t.surface2 : t.accent);
                    Draw.ctext(g, f, Lang.t(on ? "Following" : "Follow"), b.getX() + b.getWidth() - 25, b.getY() + 7, on ? t.text : 0xFFFFFFFF);
                }));
            }
        } else {
            List<ClientState.SocialPost> posts = tab == 0 ? ClientState.feed : ClientState.allPosts;
            List<Card> cs = cards(c, posts, c.w - 30);
            int total = cs.isEmpty() ? 0 : cs.get(cs.size() - 1).y() + cs.get(cs.size() - 1).h();
            scroll = Math.max(0, Math.min(scroll, Math.max(0, total - (bottom - top))));
            for (Card cd : cs) {
                int y = top + cd.y() - scroll;
                if (y < top || y + cd.h() > bottom) continue;
                final long id = cd.post().id();
                c.add(Ui.hit(c.x + c.w - 36, y + cd.h() - 13, 30, 12, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    c.send("social_like", o);
                }, (b, g, hov) -> {
                    int col = cd.post().liked() ? 0xFFEF4444 : t.dim;
                    int hx = b.getX() + 2, hy = b.getY() + 3;
                    g.fill(hx, hy, hx + 2, hy + 1, col);
                    g.fill(hx + 3, hy, hx + 5, hy + 1, col);
                    g.fill(hx, hy + 1, hx + 5, hy + 2, col);
                    g.fill(hx + 1, hy + 2, hx + 4, hy + 3, col);
                    g.fill(hx + 2, hy + 3, hx + 3, hy + 4, col);
                    Draw.text(g, c.font(), String.valueOf(cd.post().likes()), b.getX() + 9, b.getY() + 2, col);
                }));
            }
        }
        int by = c.y + c.h - 20;
        if (tab != 2 || true) {
            c.add(Ui.chip(t, c.x + 4, by, 18, 16, "^", false, () -> {
                scroll = Math.max(0, scroll - (tab == 2 ? 24 : 30));
                c.rebuild();
            }));
            c.add(Ui.chip(t, c.x + 24, by, 18, 16, "v", false, () -> {
                scroll += tab == 2 ? 24 : 30;
                c.rebuild();
            }));
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        var f = c.font();
        int top = c.y + 20, bottom = c.y + c.h - 24;
        if (tab == 3) {
            Draw.text(g, f, draft.length() + "/140", c.x + c.w - 8 - com.smartphonemod.client.ui.Draw.width(f, draft.length() + "/140"), top + 48, t.dim);
            return;
        }
        if (tab == 2) {
            if (ClientState.players.isEmpty()) Draw.ctext(g, f, Lang.t("No other players yet"), c.x + c.w / 2, c.y + 60, t.dim);
            return;
        }
        List<ClientState.SocialPost> posts = tab == 0 ? ClientState.feed : ClientState.allPosts;
        if (posts.isEmpty()) {
            Draw.ctext(g, f, Lang.t(tab == 0 ? "Follow people or post something" : "No posts yet"), c.x + c.w / 2, c.y + 60, t.dim);
            return;
        }
        g.enableScissor(c.x, top, c.x + c.w, bottom);
        for (Card cd : cards(c, posts, c.w - 30)) {
            int y = top + cd.y() - scroll;
            if (y + cd.h() < top || y > bottom) continue;
            ClientState.SocialPost p = cd.post();
            Draw.rrect(g, c.x + 4, y, c.w - 8, cd.h(), 6, t.surface);
            Draw.rrect(g, c.x + 8, y + 4, 16, 16, 8, Draw.argb(AVATARS[Math.floorMod(p.uuid().hashCode(), 8)]));
            g.text(f, p.name().substring(0, 1).toUpperCase(), c.x + 13, y + 8, 0xFFFFFFFF, false);
            Draw.text(g, f, Draw.fit(f, p.name(), c.w - 70), c.x + 28, y + 4, t.text);
            Draw.text(g, f, Fmt.shortTime(p.time()), c.x + 28, y + 13, t.dim);
            for (int i = 0; i < cd.lines().size(); i++) Draw.text(g, f, cd.lines().get(i), c.x + 12, y + 24 + i * 9, t.text);
        }
        g.disableScissor();
    }

    @Override
    public void onData(PhoneContext c) {
        c.rebuild();
    }
}

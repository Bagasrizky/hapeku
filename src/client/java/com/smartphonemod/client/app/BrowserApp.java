package com.smartphonemod.client.app;

import com.smartphonemod.client.Lang;
import com.google.gson.JsonObject;
import com.smartphonemod.client.ClientState;
import com.smartphonemod.client.MusicPlayer;
import com.smartphonemod.client.PhoneApp;
import com.smartphonemod.client.PhoneContext;
import com.smartphonemod.client.ui.Draw;
import com.smartphonemod.client.ui.Theme;
import com.smartphonemod.client.ui.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Browser simulasi: halaman internal "sm://" yang datanya hidup (dunia, pemain, perangkat) + pencarian. */
public class BrowserApp implements PhoneApp {
    private record Line(char type, String text, String target) {}

    private record Placed(Line line, int y, int h, List<String> wrapped) {}

    private static final String[][] PAGES = {
            {"home", "Home"}, {"world", "World info"}, {"players", "Player list"}, {"device", "Device info"},
            {"help", "Help"}, {"crafting", "Crafting recipes"}, {"about", "About"}, {"google", "Google"}, {"youtube", "YouTube"}};

    private final List<String> history = new ArrayList<>(List.of("sm://home"));
    private int pos;
    private int scroll;
    private String input = "";

    private String url() {
        return history.get(pos);
    }

    private void go(PhoneContext c, String target) {
        String u = normalize(target);
        if (u.equals(url())) return;
        while (history.size() > pos + 1) history.remove(history.size() - 1);
        history.add(u);
        pos++;
        scroll = 0;
        input = u;
        c.rebuild();
    }

    private static String normalize(String s) {
        s = s.trim();
        if (s.startsWith("sm://")) return s;
        String low = s.toLowerCase(Locale.ROOT).replaceFirst("^https?://", "").replaceFirst("^www\\.", "").replaceAll("/+$", "");
        if (low.equals("google.com")) return "sm://google";
        if (low.equals("youtube.com")) return "sm://youtube";
        for (String[] p : PAGES) if (p[0].equals(low)) return "sm://" + low;
        return "sm://search?q=" + s;
    }

    private String dimension() {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return "-";
        String s = mc.level.dimension().toString();
        s = s.substring(s.lastIndexOf('/') + 1).replace("]", "").trim();
        return s.replace("minecraft:", "");
    }

    private List<Line> build(PhoneContext c) {
        List<Line> l = new ArrayList<>();
        String u = url();
        var mc = Minecraft.getInstance();
        var prof = c.profile();
        if (u.startsWith("sm://search?q=")) {
            String q = u.substring("sm://search?q=".length()).toLowerCase(Locale.ROOT);
            l.add(new Line('h', Lang.t("Results: ") + q, ""));
            int n = 0;
            for (String[] p : PAGES) {
                if (p[0].contains(q) || p[1].toLowerCase(Locale.ROOT).contains(q) || Lang.t(p[1]).toLowerCase(Locale.ROOT).contains(q)) {
                    l.add(new Line('a', Lang.t(p[1]), "sm://" + p[0]));
                    n++;
                }
            }
            if (n == 0) l.add(new Line('p', Lang.t("No results. Try: world, players, crafting, help."), ""));
            return l;
        }
        switch (u) {
            case "sm://world" -> {
                l.add(new Line('h', Lang.t("World info"), ""));
                if (mc.level != null && mc.player != null) {
                    long tick = mc.level.getGameTime();
                    l.add(new Line('p', Lang.t("Dimension: ") + dimension(), ""));
                    l.add(new Line('p', Lang.t("World time: ") + tick + Lang.t(" ticks (day ") + (tick / 24000 + 1) + ")", ""));
                    l.add(new Line('p', Lang.t("Weather: ") + (mc.level.isThundering() ? Lang.t("Thunderstorm") : mc.level.isRaining() ? Lang.t("Rain") : Lang.t("Clear")), ""));
                    l.add(new Line('p', Lang.t("Position: ") + mc.player.getBlockX() + ", " + mc.player.getBlockY() + ", " + mc.player.getBlockZ(), ""));
                    long online = ClientState.players.stream().filter(ClientState.PlayerEntry::online).count() + 1;
                    l.add(new Line('p', Lang.t("Players online: ") + online, ""));
                }
            }
            case "sm://players" -> {
                l.add(new Line('h', Lang.t("Player list"), ""));
                if (ClientState.players.isEmpty()) l.add(new Line('p', Lang.t("No other players recorded yet."), ""));
                for (ClientState.PlayerEntry p : ClientState.players) {
                    l.add(new Line('p', p.name() + " - " + (p.online() ? "online" : "offline") + " - No. " + p.number(), ""));
                    boolean has = false;
                    for (var ct : prof.contacts) has |= ct.uuid.equals(p.uuid());
                    if (!has) l.add(new Line('a', Lang.t("+ Save ") + p.name(), "act:add:" + p.uuid()));
                }
            }
            case "sm://device" -> {
                l.add(new Line('h', Lang.t("Device info"), ""));
                l.add(new Line('p', Lang.t("Name: ") + prof.settings.deviceName, ""));
                l.add(new Line('p', Lang.t("Number: ") + prof.number, ""));
                l.add(new Line('p', Lang.t("Battery: ") + com.smartphonemod.client.DeviceBattery.label(), ""));
                l.add(new Line('p', Lang.t("Material: ") + prof.look.material + Lang.t(", frame ") + prof.look.frameShape, ""));
                l.add(new Line('p', Lang.t("Camera: ") + prof.look.cameraDesign + Lang.t(", case ") + prof.look.caseStyle, ""));
                l.add(new Line('p', Lang.t("Theme: ") + (prof.settings.darkTheme ? "gelap" : "terang"), ""));
            }
            case "sm://help" -> {
                l.add(new Line('h', Lang.t("Help"), ""));
                l.add(new Line('p', Lang.t("Press R to take out your phone, press R again to use it. Back is <, the circle is Home. On Home, tap Edit then pick two icons to swap them."), ""));
                l.add(new Line('p', Lang.t("Calls use each player's 6-digit number (see the Phone app). Messages are stored permanently on the server."), ""));
            }
            case "sm://crafting" -> {
                l.add(new Line('h', Lang.t("Crafting recipes"), ""));
                l.add(new Line('p', Lang.t("Phone: iron, glass pane, redstone, diamond, copper (pattern: IGI / RDR / ICI)."), ""));
            }
            case "sm://google" -> {
                l.add(new Line('h', "Google", ""));
                l.add(new Line('p', Lang.t("Search the in-game web: type in the address bar and press Go."), ""));
                l.add(new Line('a', Lang.t("Ask ChatGJLS"), "app:chatgjls"));
                for (String[] p : PAGES) if (p[0].matches("world|players|help|crafting|device")) l.add(new Line('a', Lang.t(p[1]), "sm://" + p[0]));
            }
            case "sm://youtube" -> {
                l.add(new Line('h', "YouTube", ""));
                l.add(new Line('p', MusicPlayer.index >= 0 ? Lang.t("Now playing: ") + MusicPlayer.NAMES[MusicPlayer.index] : Lang.t("Pick a video to play."), ""));
                for (int i = 0; i < Math.min(12, MusicPlayer.NAMES.length); i++) l.add(new Line('a', MusicPlayer.NAMES[i], "act:play:" + i));
            }
            case "sm://about" -> {
                l.add(new Line('h', Lang.t("MySmapho"), ""));
                l.add(new Line('p', Lang.t("For Minecraft Java 26.2 + Fabric. All sm:// pages are built from live game data; there is no internet access."), ""));
            }
            default -> {
                l.add(new Line('h', "SmartBrowser", ""));
                l.add(new Line('p', Lang.t("Internal pages:"), ""));
                for (String[] p : PAGES) if (!p[0].equals("home")) l.add(new Line('a', Lang.t(p[1]), "sm://" + p[0]));
            }
        }
        return l;
    }

    private List<Placed> layout(PhoneContext c, List<Line> lines, int width) {
        List<Placed> out = new ArrayList<>();
        int y = 0;
        for (Line ln : lines) {
            int h;
            List<String> w = null;
            switch (ln.type()) {
                case 'h' -> h = 14;
                case 'a' -> h = 18;
                default -> {
                    w = Draw.wrap(c.font(), ln.text(), width);
                    h = w.size() * 9 + 5;
                }
            }
            out.add(new Placed(ln, y, h, w));
            y += h;
        }
        return out;
    }

    @Override
    public void init(PhoneContext c) {
        Theme t = c.theme();
        EditBox box = new EditBox(c.font(), c.x + 4, c.y + 2, c.w - 30, 14, Component.literal("URL"));
        box.setMaxLength(60);
        box.setValue(input.isEmpty() ? url() : input);
        box.setResponder(s -> input = s);
        c.add(box);
        c.add(Ui.accent(t, c.x + c.w - 24, c.y + 2, 20, 14, "Go", t.accent, () -> go(c, input.isEmpty() ? url() : input)));
        int ry = c.y + 19;
        c.add(Ui.chip(t, c.x + 4, ry, 18, 12, "<", false, () -> {
            if (pos > 0) {
                pos--;
                input = url();
                scroll = 0;
                c.rebuild();
            }
        }));
        c.add(Ui.chip(t, c.x + 24, ry, 18, 12, ">", false, () -> {
            if (pos < history.size() - 1) {
                pos++;
                input = url();
                scroll = 0;
                c.rebuild();
            }
        }));
        c.add(Ui.chip(t, c.x + 44, ry, 34, 12, "Home", false, () -> go(c, "sm://home")));
        c.add(Ui.chip(t, c.x + c.w - 42, ry, 18, 12, "^", false, () -> {
            scroll = Math.max(0, scroll - 30);
            c.rebuild();
        }));
        c.add(Ui.chip(t, c.x + c.w - 22, ry, 18, 12, "v", false, () -> {
            scroll += 30;
            c.rebuild();
        }));

        int top = c.y + 34, viewH = c.h - 34 - 2, width = c.w - 12;
        List<Placed> placed = layout(c, build(c), width);
        int total = placed.isEmpty() ? 0 : placed.get(placed.size() - 1).y() + placed.get(placed.size() - 1).h();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, total - viewH)));
        for (Placed p : placed) {
            if (p.line().type() != 'a') continue;
            int y = top + p.y() - scroll;
            if (y < top || y + 16 > top + viewH) continue;
            final String target = p.line().target();
            c.add(Ui.row(t, c.x + 4, y, c.w - 8, 16, p.line().text(), "", () -> {
                if (target.startsWith("act:play:")) {
                    MusicPlayer.play(Integer.parseInt(target.substring(9)));
                    c.rebuild();
                } else if (target.startsWith("app:")) {
                    c.screen.openApp(target.substring(4), null);
                } else if (target.startsWith("act:add:")) {
                    JsonObject o = new JsonObject();
                    o.addProperty("uuid", target.substring(8));
                    c.send("add_contact", o);
                } else go(c, target);
            }));
        }
    }

    @Override
    public void render(PhoneContext c, GuiGraphicsExtractor g, int mx, int my) {
        Theme t = c.theme();
        int top = c.y + 34, viewH = c.h - 34 - 2, width = c.w - 12;
        g.fill(c.x, top - 2, c.x + c.w, top - 1, t.divider);
        g.enableScissor(c.x, top, c.x + c.w, top + viewH);
        for (Placed p : layout(c, build(c), width)) {
            int y = top + p.y() - scroll;
            if (y + p.h() < top || y > top + viewH) continue;
            if (p.line().type() == 'h') Draw.text(g, c.font(), p.line().text(), c.x + 6, y + 3, t.accent);
            else if (p.line().type() == 'p')
                for (int i = 0; i < p.wrapped().size(); i++) Draw.text(g, c.font(), p.wrapped().get(i), c.x + 6, y + 2 + i * 9, t.text);
        }
        g.disableScissor();
    }

    @Override
    public boolean onBack(PhoneContext c) {
        if (pos > 0) {
            pos--;
            input = url();
            scroll = 0;
            c.rebuild();
            return true;
        }
        return false;
    }
}
